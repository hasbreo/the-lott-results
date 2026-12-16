"""Fresh emulator, sample lines only. Pass 'upgrade' for the production signature test."""
import glob, pathlib, re, subprocess as sp, time, sys
import xml.etree.ElementTree as ET
OUT=pathlib.Path('/tmp/review')
OUT.mkdir(exist_ok=True)
PKG='com.hasbreo.lottresults'
UPGRADE='upgrade' in sys.argv
def adb(*args):
    return sp.check_output(['adb',*map(str,args)])
def shell(*args):
    return adb('shell',*args)
def tree():
    for _ in range(5):
        try:
            shell('uiautomator','dump','/sdcard/ui.xml')
            return list(ET.fromstring(adb('exec-out','cat','/sdcard/ui.xml')).iter('node'))
        except Exception:
            time.sleep(.5)
    raise AssertionError('Could not read UI')
def labels(ns):
    return [x.get('text') for x in ns if x.get('text')]
def find(name,occ=0,tries=6):
    for _ in range(tries):
        ns=tree()
        found=[x for x in ns if x.get('text','').casefold()==name.casefold() or x.get('content-desc','').casefold()==name.casefold()]
        if len(found)>occ:return found[occ]
        time.sleep(.5)
    raise AssertionError((name,labels(ns)))
def bounds(node):
    return list(map(int,re.findall(r'\d+',node.get('bounds'))))
def hit(node):
    a,b,c,d=bounds(node)
    shell('input','tap',(a+c)//2,(b+d)//2)
    time.sleep(.4)
def tap(name,occ=0):hit(find(name,occ))
def back():
    shell('input','keyevent','KEYCODE_BACK');time.sleep(.4)
def down():shell('input','swipe',530,1730,530,650,320)
def capture(name):
    path=OUT/(name+'.png')
    path.write_bytes(adb('exec-out','screencap','-p'))
def install(path):
    out=adb('install','-r',path);print(out)
    assert b'Success' in out
    shell('pm','grant',PKG,'android.permission.POST_NOTIFICATIONS')
    shell('am','start','-W','-n',PKG+'/.Main')
def seed():
    install('/tmp/old.apk')
    for i,seq in enumerate(('1 3 6 8 15 21 31','2 9 11 26 35 41')):
        # Open the legacy draw editor in the centre of the result screen.
        find('View result  ›',1,tries=20)
        tap('View result  ›',i)
        find('WINNING NUMBERS')
        tap('Edit')
        find('Saved lines')
        hit(next(n for n in tree() if n.get('class')=='android.widget.EditText'))
        shell('input','text',seq.replace(' ','%s'))
        tap('Save')
        find('Line 1')
        capture('seeded'+str(i))
        print('CHECK: seeded legacy game',i)
        shell('am','force-stop',PKG)
        if not i:shell('am','start','-W','-n',PKG+'/.Main')
    print('CHECK: build 106 seeded')
def review():
    shell('wm','size','1080x2400');shell('wm','density','440')
    if UPGRADE:seed()
    install('distribution/The-Lott-Results.apk' if UPGRADE else glob.glob('build/outputs/apk/debug/*.apk')[0])
    find('Your draws');find('Check draw',1,20)
    capture('home')
    assert not any(t.isdigit() for t in labels(tree()))
    if UPGRADE:
        tap('My lines');find('31');find('41');capture('lines')
        observed=[int(t) for t in labels(tree()) if t.isdigit()]
        assert observed==[1,3,6,8,15,21,31,2,9,11,26,35,41],observed
        print('CHECK: both games migrated');tap('Draws')
    for i,game in enumerate(('life','wind')):
        tap('Check draw',0)
        find('WINNING NUMBERS');find('SUPPLEMENTARIES')
        ns=tree();ys={x.get('text'):bounds(x)[1] for x in ns}
        main=[x.get('text') for x in ns if x.get('text','').isdigit() and ys['WINNING NUMBERS']<bounds(x)[1]<ys['SUPPLEMENTARIES']-45]
        assert len(main)==7-i,labels(ns)
        if UPGRADE:
            find('Line 1')
            if 'Confirm these lines for this draw' in labels(tree()):
                tap('Confirm these lines for this draw');tap('Confirm');find('Your lines')
        if not UPGRADE:
            tap('Add a line');find('Add a line')
            for num in main:tap(num+', available')
            capture('edit')
            for _ in range(4):
                if 'Save line' in labels(tree()):break
                down()
            tap('Save line')
            find('Div 1')
            assert sum('winning match' in n.get('content-desc','') for n in tree())==7-i
            print('CHECK: matches + division',game)
        capture(game)
        for _ in range(4):
            if 'Prize divisions' in labels(tree()):break
            down()
        tap('Prize divisions');find('Div 1');capture('prizes'+str(i));back()
        shell('input','swipe',195,880,880,880,300);find('WINNING NUMBERS')
        assert any('Earlier draw' in s for s in labels(tree())),labels(tree())
        back()
    tap('History');find('Draw history');capture('history');tap('My winnings');find('PUBLISHED CASH DIVIDENDS')
    back();tap('My lines');find('Line 1',1);capture('lines')
    tap('Line 1');find('Edit line 1');capture('edit');back()
    tap('Options');find('Animated draw reveal');tap('Animated draw reveal');tap('Send test notification')
    assert b'Test draw alert' in shell('dumpsys','notification','--noredact')
    back();tap('Draws');shell('wm','density',480);time.sleep(2)
    find('View result',1);capture('compact')
    assert not adb('logcat','-d','-b','crash').count(PKG.encode())
    print('CHECK: history, swipe, lines, options, alerts and compact layout passed')
try:review()
except Exception:
    capture('failure')
    print(adb('logcat','-d','-b','crash').decode()[-1800:])
    raise
