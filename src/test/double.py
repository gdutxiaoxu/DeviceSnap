#!/usr/bin/env python3
"""Test fixture for device protocols. No physical device is touched."""
from pathlib import Path
import json, sys, shutil, signal, time

folder = Path(sys.argv[0]).parent
a = sys.argv[1:]
with (folder/'calls').open('a') as f:
    print(json.dumps(a), file=f)

def copy(ext, output):
    shutil.copyfile(folder / ('sample.'+ext),output)

if a == ['list','targets']:
    print('harmony-test')
elif a[:2] == ['-t','harmony-test']:
    op=a[2:]
    if op[0:2]==['shell','param']:
        print('Mate')
    elif op[0:2]==['shell','aa']:
        if '--ps' in op:
            assert op[-2]=='CustomizedFileName'
            (folder/'name').write_text(op[-1])
        print('start ability successfully')
    elif op[:3]==['shell','mediatool','query']:
        name=(folder/'name').read_text()
        assert op[3]==name
        print('uri: file://media/Photo/2/VID_1/'+name)
    elif op[:3]==['shell','mediatool','recv']:
        assert op[3].startswith('file://media/Photo/')
        print('success\n/data/local/tmp/'+(folder/'name').read_text())
    elif op[:2]==['file','recv']:
        assert op[2].startswith('/data/local/tmp/dc_')
        if op[2].endswith('.mp4') and not (folder/'tried').exists():
            (folder/'tried').touch()
            sys.exit('fake disconnect')
        copy(op[2].split('.')[-1],op[3])
    else:
        assert op[1] in ('rm','snapshot_display')
elif a[:3]==['devicectl','list','devices']:
    print(json.dumps({'result':{'devices':[{'hardwareProperties':{'udid':'usb-test','platform':'iOS','reality':'physical'},'deviceProperties':{'name':'iPhone','developerModeStatus':'disabled' if (folder/'disabled').exists() else 'enabled'},'connectionProperties':{'tunnelState':'connected'}}]}}))
elif a[:3]==['devicectl','device','capture']:
    assert a[4:7]==['--device','usb-test','--destination']
    if a[3]=='screenshot':
        copy('png',a[7])
    else:
        assert a[3]=='screenrecording' and a[-1]=='h264'
        def finish(*_):
            copy('mp4',a[7])
            sys.exit(0)
        signal.signal(signal.SIGINT,finish)
        (folder/'recording').touch()
        time.sleep(15)
        sys.exit(1)
elif a[:3]==['simctl','list','devices']:
    print('{"devices":{}}')
elif a[0]=='-P':
    assert a[1] in ['5037','5048']
    print('List of devices attached\nabc device model:Test')
else:
    sys.exit('unexpected command: '+str(a))
