"""Real signed app journeys driven by remote keys, with public native observations."""
from pathlib import Path
import datetime, hashlib, json, sys, time, uuid
ROOT=Path(__file__).resolve().parents[1]
sys.path.insert(0,str(ROOT/'tools'))
import check_remote_navigation as remote
device=remote.device
device.OUT=ROOT/'evidence'/'account-check'
device.OUT.mkdir(parents=True,exist_ok=True)
OUT=ROOT/'evidence'/'remote-check'
PHASE='autoplay'
REPORT=dict(operation_id=str(uuid.uuid4()),time_utc=datetime.datetime.now(datetime.timezone.utc).isoformat(),release=device.VERSION,
            apk_sha256=hashlib.sha256(device.APK.read_bytes()).hexdigest(),navigation_uses_taps=False,checks={},observations=[],logging_failure=False)

def save():
    OUT.mkdir(parents=True,exist_ok=True);(OUT/('final-'+PHASE+'.json')).write_text(json.dumps(REPORT,indent=2)+'\n',encoding='utf-8')
def focus(state):
    return next((v['caption'] for v in state['public_controls'] if v['focused'] and v['caption']),next((v['caption'] for v in state['public_controls'] if v.get('selected') and v['caption']),''))
def names(state):return [n['caption'] for n in state['public_controls']]
def observe(label):
    state=remote.observe();REPORT['observations'].append(dict(label=label,state=state,time_utc=datetime.datetime.now(datetime.timezone.utc).isoformat()));save();return state
def check(label,condition,**facts):
    REPORT['checks'][label]=bool(condition);REPORT['observations'].append(dict(label=label,**facts));save()
    print(json.dumps(dict(check=label,outcome='success' if condition else 'failure',**facts)),flush=True)
    if not condition:raise AssertionError(label)
def key(name,label=None,wait=.15):
    device.adb('shell','input','keyevent','KEYCODE_'+name);time.sleep(wait);return observe(label or name)
def wait_for(predicate,label,seconds=35):
    began=time.monotonic()
    while True:
        state=remote.observe()
        if predicate(state):
            REPORT['observations'].append(dict(label=label,elapsed_ms=round((time.monotonic()-began)*1000),state=state));save();return state
        if time.monotonic()-began>seconds:
            REPORT['observations'].append(dict(label=label+'-timeout',state=state));save();raise RuntimeError('Expected native state did not arrive: '+label)
        time.sleep(.4)
def main_screen():
    state=observe('current')
    for _ in range(8):
        if 'Active profile image' in names(state) and any(v['caption']=='Sign out' and v['enabled'] for v in state['public_controls']):return state
        state=key('BACK')
    raise RuntimeError('Main screen not restored')
def main_focus(caption):
    state=main_screen()
    if focus(state)=='Active profile image':state=key('DPAD_RIGHT')
    if focus(state) in ('Sign out','Sign in','Diagnostic report'):state=key('DPAD_DOWN')
    for _ in range(10):
        if focus(state)=='For You':break
        state=key('DPAD_UP')
    menu=['For You','Disney+','Hulu','ESPN','Watchlist','Continue Watching','Search','Settings']
    for _ in range(menu.index(caption)):state=key('DPAD_DOWN')
    check('main-focus-'+caption,focus(state)==caption);return state
def search(query):
    main_focus('Search');key('DPAD_CENTER',wait=.5)
    state=observe('search-input')
    check('search-query-focused',any(v['resource_id']=='search_query' and v['focused'] for v in state['public_controls']))
    device.adb('shell','input','keyevent',*(['KEYCODE_DEL']*60))
    device.adb('shell','input','text',query.replace(' ','%s'));time.sleep(2)
    state=key('BACK','dismiss-search-keyboard',wait=.4)
    if any(v['resource_id']=='search_query' for v in state['public_controls']):state=key('BACK','dismiss-search-dialog',wait=.4)
    return wait_for(lambda s:any(v['caption']==query and v['enabled'] for v in s['public_controls']),'real-search-results')
def choose_title(query):
    state=search(query)
    for _ in range(30):
        if focus(state)==query:break
        state=key('DPAD_DOWN')
    check('search-exact-title',focus(state)==query)
    key('DPAD_CENTER');return wait_for(lambda s:'Content titles' not in names(s) and any(v['caption']!='Diagnostic report' and v['enabled'] for v in s['public_controls']),'canonical-title-page')
def seconds(value):
    total=0
    for part in value.split(':'):total=total*60+int(part)
    return total
def timeline(state):
    controls=state['controls'];return seconds(controls['exo_position']['text']),seconds(controls['exo_duration']['text'])
def player_ready():
    prior=[-1]
    def advancing(state):
        if not state['controls'].get('exo_duration',{}).get('text'):
            if 'Show player controls' in names(state):device.adb('shell','input','keyevent','KEYCODE_DPAD_UP')
            return False
        position,duration=timeline(state);advanced=duration>60 and prior[0]>=0 and position>prior[0];prior[0]=position;return advanced
    # A timeline can appear before licenses/first frame. Start the idle check
    # only once the real native playback clock has advanced.
    return wait_for(advancing,'native-player-ready',45)
# Regression: no skip commands between the near-end seek and the new timeline.
# Reuse the same real provider selection from the prior 0.7.9 remote audit.
try:
    assert 'emulator-5580' in device.adb('get-serialno')
    state=choose_title('The Simpsons')
    for _ in range(8):
        if focus(state)=='Season 2': break
        state=key('DPAD_DOWN')
    check('numbered-season',focus(state)=='Season 2')
    key('DPAD_CENTER')
    def episodes(s):
        return [v['caption'] for v in s['public_controls'] if v['class']=='android.widget.FrameLayout' and v['clickable'] and v['caption']]
    state=wait_for(lambda s:len(episodes(s))>=2,'episode-list')
    first,second=episodes(state)[:2]
    check('two-distinct-episodes',focus(state)==first and first!=second,first=first,second=second)
    key('DPAD_CENTER')
    state=player_ready()
    check('first-advancing',timeline(state)[1]>60)
    if state['controls'].get('exo_play_pause',{}).get('visible'): key('BACK','hide-controls')
    state=key('DPAD_CENTER','pause-first')
    check('paused-for-seek',state['controls']['exo_play_pause']['description']=='Play')
    position,duration=timeline(state)
    count=max(0,(duration-position-18)//10)
    for n in range(0,count,36):
        device.adb('shell','input','keyevent',*(['KEYCODE_DPAD_RIGHT']*min(36,count-n)))
    state=observe('first-tail')
    position,duration=timeline(state)
    check('near-actual-end',8<=duration-position<=36,position=position,duration=duration)
    device.adb('shell','input','keyevent','KEYCODE_DPAD_CENTER')
    # Poll Android's public media session read-only. Never log title, profile or media addresses.
    import re
    began=time.monotonic()
    seen=[]
    while time.monotonic()-began < 82:
        raw=device.adb('shell','dumpsys','media_session')
        current=raw.partition('package='+device.PACKAGE)[2].split('package=',1)[0]
        match=re.search(r'state=PlaybackState .*?state=(?:PLAYING\()?3\)?, position=(\d+)',current)
        if match:
            ms=int(match.group(1))
            if ms>=0 and ms<(position-1)*1000:
                seen.append(ms)
                if len(seen)>=2 and ms>seen[0]+500:break
        time.sleep(.8)
    check('autoplay-with-no-input',len(seen)>=2 and seen[-1]>seen[0]+500,elapsed_seconds=round(time.monotonic()-began,1),timeline_ms=seen[-8:])
    state=player_ready()
    check('new-playback-advances',timeline(state)[1]>60,position=timeline(state)[0],duration=timeline(state)[1])
    if state['controls'].get('exo_play_pause',{}).get('visible'): key('BACK','dismiss-controls')
    key('BACK','return-from-autoplay')
    state=wait_for(lambda s:focus(s)==second,'second-episode-selected',12)
    check('selected-return-is-actual-next',focus(state)==second,expected=second,actual=focus(state))
    state=key('BACK')
    check('parent-season-preserved',focus(state)=='Season 2')
    REPORT['outcome']='success'
except Exception as e:
    import traceback
    REPORT.update(outcome='failure',error_type=type(e).__name__,line=traceback.extract_tb(e.__traceback__)[-1].lineno)
    raise
finally:
    save()
