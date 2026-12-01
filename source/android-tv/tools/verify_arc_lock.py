"""Fail closed on unrequested arc changes. This tool never rewrites the lock."""
from pathlib import Path
import hashlib,json,re,time,uuid,datetime,platform,sys
ROOT=Path(__file__).resolve().parents[1]
UI=ROOT/'app/src/main/java/com/scotty/disneyhulutv/TvUi.java'
ART=ROOT/'app/src/main/java/com/scotty/disneyhulutv/ArtworkLoader.java'

def section(text,start,end):
    if text.count(start)!=1 or text.count(end)!=1:raise ValueError('Protected source anchor missing or duplicated')
    a=text.index(start);b=text.index(end,a)
    return text[a:b]

def protected_sections(ui,art):
    renderer=section(ui,'    Stage arc(String heading,','    Stage landing(')
    renderer,count=re.subn(r'(?m)^(        ImageView hero=image\(s,)-?\d+,-?\d+,\d+,\d+(,true,"",main\);)$',r'\1CIRCLE_GEOMETRY\2',renderer)
    if count!=1:raise ValueError('Circle-only geometry allowance is not recognizable')
    return {
        'arc_path_and_placement':section(ui,'    private static Path genreGuide()','    Stage arc(String heading,'),
        'arc_renderer_except_circle_dimensions':renderer,
        'guide_and_disney_mark_drawing':section(ui,'    private final class ArcLine','    private final class TitleOrb'),
        'stage_measurement_and_scaling':section(ui,'        @Override protected void onMeasure','    private void header('),
        'selector_text_factory':section(ui,'    TextView text(String value,','    final class Stage'),
        'hulu_studio_mark_fitting':section(art,'    private static final class StudioLogo','    CompletableFuture<Void> prepare(')
    }

def validate_circle(ui):
    match=re.search(r'ImageView hero=image\(s,(-?\d+),(-?\d+),(\d+),(\d+),true,"",main\);',ui)
    if not match:raise ValueError('Circle geometry is not recognizable')
    left,top,width,height=map(int,match.groups())
    if min(width,height)<=0:raise ValueError('Invalid circle size')
    cx,cy=left+width/2,top+height/2
    for i in range(1001):
        t=i/1000;x,y=220+520*t,356+288*t*(1-t)
        if ((x-cx)/(width/2))**2+((y-cy)/(height/2))**2<=1:raise ValueError('Circle would cover the protected visible arc')
    return {'left':left,'top':top,'width':width,'height':height,'arc_not_covered':True}

def hashes():return {name:hashlib.sha256(value.encode('utf-8')).hexdigest() for name,value in protected_sections(UI.read_text(encoding='utf-8'),ART.read_text(encoding='utf-8')).items()}

def verify():
    started=time.monotonic();r={'operation_id':str(uuid.uuid4()),'time_utc':datetime.datetime.now(datetime.timezone.utc).isoformat(),'operation':'arc_layout_lock','stage':'source_and_reference_verification','environment':{'system':platform.system(),'python':platform.python_version()},'logging_failure':False}
    try:
        lock=json.loads((ROOT/'design/ARC_LAYOUT_LOCK.json').read_text(encoding='utf-8'));actual=hashes();r['circle']=validate_circle(UI.read_text(encoding='utf-8'))
        line=section(UI.read_text(encoding='utf-8'),'    private static Path genreGuide()','    private record CurveSlot')
        if hashlib.sha256(line.encode('utf-8')).hexdigest()!=lock['locked_visible_line_sha256']:raise ValueError('The existing visible line was changed')
        if set(actual)!=set(lock['protected_source_sha256']):raise ValueError('Protected source section list changed')
        mismatch=[name for name,sha in actual.items() if lock['protected_source_sha256'][name]!=sha]
        for name,expected in lock['reference_assets_sha256'].items():
            path=(ROOT/name).resolve()
            if not path.is_relative_to(ROOT.resolve()):raise ValueError('Reference path escapes the project')
            if hashlib.sha256(path.read_bytes()).hexdigest()!=expected:mismatch.append(name)
        r.update(protected_sections=len(actual),reference_assets=len(lock['reference_assets_sha256']),mismatched_sections=mismatch)
        if mismatch:raise ValueError('Arc lock mismatch. Preserve the arc; do not regenerate expected hashes to make this pass.')
        r['outcome']='success'
    except Exception as error:r.update(outcome='failure',exception_type=type(error).__name__,error=str(error),exception_location='tools/verify_arc_lock.py:verify')
    r['elapsed_ms']=round((time.monotonic()-started)*1000)
    try:
        out=ROOT/'evidence/arc-lock-last-check.json';out.parent.mkdir(parents=True,exist_ok=True);out.write_text(json.dumps(r,indent=2)+'\n',encoding='utf-8')
    except Exception as error:r.update(outcome='failure',logging_failure=True,logging_exception_type=type(error).__name__)
    return r

if __name__=='__main__':
    result=verify();print(json.dumps(result));raise SystemExit(0 if result['outcome']=='success' else 1)
