"""Inspect the real signed-in TV app; never export credentials or private UI text."""
from pathlib import Path
from xml.etree import ElementTree as ET
import argparse,subprocess,json,re,time,uuid,datetime,hashlib

ROOT=Path(__file__).resolve().parents[1]
ADB=ROOT.parent/'Amazon/SmoothPrimeAndroid/.toolchain/sdk/platform-tools/adb.exe'
APK=ROOT/'app/build/outputs/apk/release/app-release.apk'
VERSION=json.loads((APK.parent/'output-metadata.json').read_text())['elements'][0]['versionName']
OUT=ROOT/'evidence/releases'/VERSION.split('-')[0]/'account-check'
PACKAGE='com.scotty.disneyhulutv'

def adb(*args):
    return subprocess.check_output([str(ADB),'-s','emulator-5580',*args],timeout=40).decode(errors='replace').strip()

def nodes():
    for attempt in range(2):
        raw=adb('exec-out','uiautomator','dump','/proc/self/fd/1');start=raw.find('<?xml');end=raw.rfind('</hierarchy>')
        if start>=0 and end>=0:return list(ET.fromstring(raw[start:end+12]).iter('node'))
        time.sleep(.5)
    raise RuntimeError('UI stream unavailable after bounded retry; do not run concurrent UI inspections')

def private(current):
    return any(n.get('class')=='android.widget.EditText' and not(n.get('package')==PACKAGE and n.get('resource-id')==PACKAGE+':id/search_query') or 'Choose a profile' in n.get('text','') or 'Code expires in' in n.get('text','') for n in current)

def click(label):
    current=nodes()
    if private(current) and label not in ['Diagnostic report','Save / share']:raise RuntimeError('Manual account screen preserved')
    found=[n for n in current if n.get('clickable')=='true' and label.casefold() in [n.get('text','').casefold(),n.get('content-desc','').casefold()]]
    if len(found)!=1:raise RuntimeError('Public clickable control missing or not unique')
    p=list(map(int,re.findall(r'\d+',found[0].get('bounds',''))));adb('shell','input','tap',str((p[0]+p[2])//2),str((p[1]+p[3])//2))

def state():
    current=nodes();hidden=private(current)
    return {'manual_account_screen':hidden,'packages':sorted(set(n.get('package','') for n in current)),
        'public_controls':[] if hidden else [{'caption':n.get('content-desc') or n.get('text'),'focused':n.get('focused')=='true','enabled':n.get('enabled')=='true','class':n.get('class')} for n in current if n.get('clickable')=='true'],
        'public_failure_status':[] if hidden else [n.get('text') for n in current if n.get('text','').startswith(('Playback failed:','Playback could not start at','The player could not start.'))]}

def collect(name):
    current=nodes()
    if not any(n.get('text')=='Complete diagnostic report' for n in current):click('Diagnostic report')
    click('Save / share')
    for attempt in range(8):
        current=nodes()
        if any('actual_content_uri_read' in n.get('text','') for n in current):break
        if any(n.get('clickable')=='true' and n.get('text','').casefold()=='copy report (test emulator)' for n in current):click('COPY REPORT (test emulator)')
        time.sleep(.5)
    else:raise RuntimeError('Diagnostic receiver did not finish its real Content URI read')
    receipt=json.loads(adb('exec-out','run-as','com.smoothprime.exportcheck','cat','files/receipt.json'))
    report=adb('exec-out','run-as','com.smoothprime.exportcheck','cat','files/received-report.jsonl')+'\n'
    if not all(receipt.get(k) for k in ['actual_content_uri_read','read_permission_granted','declared_bytes_match']):raise RuntimeError('Report transfer incomplete')
    if receipt['sha256']!=hashlib.sha256(report.encode()).hexdigest():raise RuntimeError('Report hash differs')
    rows=[json.loads(s) for s in report.splitlines() if s.strip()];header=rows[0]
    if header.get('event')!='report_status' or header.get('release')!=VERSION:raise RuntimeError('Report header does not belong to this app release')
    run=header['run_id'];current=[x for x in rows if x.get('run_id')==run]
    if any(x.get('logging_failure') for x in rows):raise RuntimeError('Diagnostic logging failure')
    (OUT/('complete-report-'+name+'.jsonl')).write_bytes(report.encode('utf-8'));adb('shell','input','keyevent','KEYCODE_BACK')
    events=['account_verified','profile_selection_verified','provider_menus_loaded','catalog_page_displayed','playback_plan_ready','playback_response_structure','drm_keys_loaded','video_first_frame','playback_heartbeat','player_error','player_released','login_failure']
    return {'run_id':run,'receipt':receipt,'facts':[x for x in current if x.get('event') in events or x.get('event')=='http_response' and x.get('stage','').startswith('playback')][-18:]}

def main():
    parser=argparse.ArgumentParser();parser.add_argument('action',choices=['install','state','click','back','key','collect','screenshot']);parser.add_argument('value',nargs='?');parser.add_argument('--wait',type=int,default=0);args=parser.parse_args()
    OUT.mkdir(exist_ok=True,parents=True);result={'operation_id':str(uuid.uuid4()),'time_utc':datetime.datetime.now(datetime.timezone.utc).isoformat(),'release':VERSION,'action':args.action,'logging_failure':False};started=time.monotonic()
    try:
        if args.action=='install':
            if private(nodes()):raise RuntimeError('Manual account screen preserved; install deferred')
            adb('shell','am','force-stop',PACKAGE);adb('install','-r',str(APK));adb('shell','am','force-stop',PACKAGE);launch=adb('shell','am','start','-W','-f','0x10008000','-n',PACKAGE+'/.MainActivity')
            installed=adb('shell','pm','path',PACKAGE).splitlines()[0].removeprefix('package:');raw=subprocess.check_output([str(ADB),'-s','emulator-5580','exec-out','cat',installed],timeout=30)
            result['apk_sha256']=hashlib.sha256(raw).hexdigest()
            if result['apk_sha256']!=hashlib.sha256(APK.read_bytes()).hexdigest():raise RuntimeError('Installed APK differs')
            result['in_place_signed_upgrade']=True;result['launch_reported_ok']='Status: ok' in launch
        elif args.action=='click':click(args.value)
        elif args.action=='back':adb('shell','input','keyevent','KEYCODE_BACK')
        elif args.action=='key':
            if args.value not in ['KEYCODE_DPAD_LEFT','KEYCODE_DPAD_RIGHT','KEYCODE_DPAD_UP','KEYCODE_DPAD_DOWN','KEYCODE_DPAD_CENTER','KEYCODE_MEDIA_PLAY_PAUSE','KEYCODE_MEDIA_FAST_FORWARD']:raise RuntimeError('Unsupported check key')
            if private(nodes()):raise RuntimeError('Manual account screen preserved')
            adb('shell','input','keyevent',args.value)
        elif args.action=='collect':result.update(collect(args.value or result['operation_id']))
        elif args.action=='screenshot':
            current=nodes()
            if private(current) or any('SurfaceView' in n.get('class','') for n in current):raise RuntimeError('Private or protected screen cannot be captured')
            if not args.value or not re.fullmatch('[a-z0-9-]+',args.value):raise RuntimeError('Screenshot label invalid')
            (OUT/(args.value+'.png')).write_bytes(subprocess.check_output([str(ADB),'-s','emulator-5580','exec-out','screencap','-p'],timeout=20))
        if args.wait:
            if args.wait<0 or args.wait>50:raise RuntimeError('Wait bound exceeded')
            print(json.dumps({'stage':'observing_actual_app','wait_seconds':args.wait}),flush=True);time.sleep(args.wait)
        if args.action!='collect':result.update(state())
        result['outcome']='success'
    except Exception as error:result.update(outcome='failure',exception_type=type(error).__name__,detail=str(error))
    result['elapsed_ms']=round((time.monotonic()-started)*1000);(OUT/('check-'+result['operation_id']+'.json')).write_text(json.dumps(result,indent=2)+'\n',encoding='utf-8');print(json.dumps(result,indent=2))
    if result['outcome']!='success':raise SystemExit(1)

if __name__=='__main__':main()
