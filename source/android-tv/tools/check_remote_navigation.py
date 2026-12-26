"""Real remote-only public focus trace. Never uses taps or reads private account UI."""
import argparse, datetime, hashlib, json, time, uuid
from pathlib import Path
import check_signed_in_emulator as device

OUT = device.ROOT / 'evidence/releases' / device.VERSION.split('-')[0] / 'remote-check'
KEYS = {name: 'KEYCODE_' + name for name in (
    'DPAD_UP', 'DPAD_DOWN', 'DPAD_LEFT', 'DPAD_RIGHT', 'DPAD_CENTER', 'BACK',
    'ENTER', 'NUMPAD_ENTER', 'BUTTON_A', 'BUTTON_B', 'BUTTON_SELECT')}

def observe():
    raw = device.adb('shell', 'am', 'instrument', '-w', 'com.scotty.tvplayer.observer/.TimelineReader')
    line = next((line for line in raw.splitlines() if 'native_controls_json=' in line), '')
    if not line:
        raise RuntimeError('Native public-focus observer did not return a result')
    state = json.loads(line.split('native_controls_json=', 1)[1])
    if state['outcome'] != 'success':
        raise RuntimeError('Native public-focus observation failed; account UI preserved')
    state['public_controls'] = [n for n in state['public_controls'] if n['visible']]
    return state

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('label')
    parser.add_argument('keys', nargs='*', choices=list(KEYS))
    parser.add_argument('--wait', type=float, default=.25)
    args = parser.parse_args()
    if not args.label.replace('-', '').isalnum():
        raise ValueError('Invalid evidence label')
    OUT.mkdir(parents=True, exist_ok=True)
    report = dict(operation_id=str(uuid.uuid4()), time_utc=datetime.datetime.now(datetime.timezone.utc).isoformat(),
                  operation='actual_remote_only_focus_trace', release=device.VERSION,
                  navigation_uses_taps=False, steps=[], logging_failure=False)
    started = time.monotonic()
    try:
        report['initial'] = observe()
        for key in args.keys:
            before = report['steps'][-1]['after'] if report['steps'] else report['initial']
            began = time.monotonic()
            device.adb('shell', 'input', 'keyevent', KEYS[key])
            time.sleep(args.wait)
            after = observe()
            step = dict(attempt_id=str(uuid.uuid4()), key=key,
                        before_focus=[n['caption'] for n in before['public_controls'] if n['focused']],
                        after=after, elapsed_ms=round((time.monotonic()-began)*1000))
            report['steps'].append(step)
            print(json.dumps(dict(key=key, focus=[n['caption'] for n in after['public_controls'] if n['focused']],
                                  enabled=sum(n['enabled'] for n in after['public_controls']))), flush=True)
        report['outcome'] = 'success'
    except Exception as error:
        report.update(outcome='failure', exception_type=type(error).__name__, error=str(error))
        raise
    finally:
        report['elapsed_ms'] = round((time.monotonic()-started)*1000)
        (OUT/(args.label+'.json')).write_text(json.dumps(report, indent=2)+'\n', encoding='utf-8')

if __name__ == '__main__':
    main()
