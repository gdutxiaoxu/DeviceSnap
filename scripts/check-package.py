"""Check the distribution, not just the source tree. Run from the repository root."""
from io import BytesIO
from pathlib import Path
import re
from xml.etree import ElementTree
from zipfile import ZipFile

root = Path('build')
archive = root / (root / 'plugin-archive.txt').read_text().strip()
with ZipFile(archive) as package:
    assert [item.filename for item in package.infolist() if not item.is_dir()] == ['DeviceSnap/lib/device-snap.jar']
    jar = ZipFile(BytesIO(package.read('DeviceSnap/lib/device-snap.jar')))

meta = ElementTree.fromstring(jar.read('META-INF/plugin.xml'))
assert meta.findtext('id') == 'io.github.gdutxiaoxu.devicesnap'
assert meta.findtext('name') == 'DeviceSnap'
assert archive.name == 'DeviceSnap-' + meta.findtext('version') + '.zip'
assert meta.find('vendor').get('email') == 'gdutxiaoxu@163.com'
assert meta.find('idea-version').get('since-build') == '253'
for file in ['LICENSE', 'LICENSE_ZH.md', 'COMMERCIAL_LICENSE.md', 'NOTICE', 'PRIVACY.md']:
    assert jar.read('META-INF/' + file) == Path(file).read_bytes()
icon = ElementTree.fromstring(jar.read('META-INF/pluginIcon.svg'))
assert icon.get('width') == icon.get('height') == '40'
for name in jar.namelist():
    if name.endswith('/'):
        continue
    assert name.startswith(('capture/', 'META-INF/', 'messages/')) or name == 'capture.svg', name
    assert not name.endswith(('.log', '.mp4', '.jpeg', '.png', '.py', '.env', '.key')), name
    assert b'/Users/' not in jar.read(name), name

def bundle(suffix):
    data = jar.read('messages/DeviceSnapBundle' + suffix + '.properties').decode()
    entries = [line.split('=', 1) for line in data.splitlines() if line]
    assert len(dict(entries)) == len(entries)
    return {key: sorted(re.findall(r'\{\d+\}', value)) for key, value in entries if value}

english = bundle('')
assert english == bundle('_zh_CN')
for action in meta.findall('actions/action'):
    assert 'action.' + action.get('id') + '.text' in english
for file in Path('src/main/kotlin').rglob('*.kt'):
    assert set(re.findall(r'\btr\("([^"]+)"', file.read_text())) <= english.keys()
print('PASS distribution structure, metadata, attribution, bundled documents and', len(english), 'message keys')
