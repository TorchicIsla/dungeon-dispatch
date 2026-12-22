#!/usr/bin/env python3
"""Checks a finished APK: this app's name, ID and title screen, one game only, the converter inside, and no game files.
Usage: check-apk.py <apk>    (needs ANDROID_HOME with build-tools)"""
import glob, io, os, subprocess, sys, zipfile

apk = sys.argv[1]
env = {}
for line in open(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'upstream.env')):
    if '=' in line and not line.startswith('#'):
        key, value = line.strip().split('=', 1)
        env[key] = value.strip('"')
tools = sorted(glob.glob(os.environ['ANDROID_HOME'] + '/build-tools/*/'))[-1]
badging = subprocess.run([tools + 'aapt2', 'dump', 'badging', apk], capture_output=True, text=True, check=True).stdout
signed = subprocess.run([tools + 'apksigner', 'verify', apk], capture_output=True, text=True).returncode == 0

z = zipfile.ZipFile(apk)
names = z.namelist()
packer = zipfile.ZipFile(io.BytesIO(z.read('assets/pack/tools.zip')))
games = {n.split('/')[2] for n in packer.namelist() if n.startswith('dm/games/') and n.endswith('/game.tsv')}
libs = {os.path.basename(n) for n in names if n.startswith('lib/arm64-v8a/')}
need = {'libpython3.14.so', 'libnxpack.so', 'libdmsh_xlate.so', 'libSPIRV-Tools-shared.so', 'libnximport.so'}
launchers = [l for l in badging.splitlines() if l.startswith('launchable-activity')]
game_files = [n for n in names if n.lower().endswith(('.nsp', '.xci', '.nca', '.nso', '.keys'))]

checks = [
    ('zip is intact', z.testzip() is None),
    ('signature is valid', signed),
    ('app ID', f"name='dev.nxnative.android.{env['APP_ID']}'" in badging),
    ('app name', f"application-label:'{env['APP_NAME']}'" in badging),
    ('title screen is the only icon', len(launchers) == 1 and 'DispatchHome' in launchers[0]),
    ('one game only', games == {env['TITLE_ID']}),
    ('game profile is inside', any(n == f"assets/profiles/{env['TITLE_ID']}.profile.bin" for n in names)),
    ('native libraries', need <= libs and any(l.startswith('libnxhost') for l in libs)),
    ('no game files or keys', not game_files),
]
for what, ok in checks:
    print(('ok      ' if ok else 'FAILED  ') + what)
print('\n'.join(l for l in badging.splitlines() if l.startswith(('package', 'minSdk', 'sdkVersion', 'targetSdk', 'launchable'))))
print('libraries:', ' '.join(sorted(libs)))
print('games:', ' '.join(sorted(games)))
sys.exit(0 if all(ok for _, ok in checks) else 1)
