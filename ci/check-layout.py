import subprocess as sp, xml.etree.ElementTree as ET, re, time, pathlib, base64
def adb(*args): return sp.check_output(['adb',*args])
def tree():
 adb('shell','uiautomator','dump','/sdcard/ui.xml')
 return ET.fromstring(adb('exec-out','cat','/sdcard/ui.xml'))
def find(label):
 for retry in range(15):
  for node in tree().iter('node'):
   if node.get('text')==label:return node
  time.sleep(1)
 raise AssertionError(label)
def tap(label):
 node=find(label);x,y,r,b=map(int,re.findall(r'\d+',node.get('bounds')));adb('shell','input','tap',str((x+r)//2),str((y+b)//2));time.sleep(.5)
def capture(name):
 path=pathlib.Path('/tmp/'+name+'.png');path.write_bytes(adb('exec-out','screencap','-p'))
find('Your draws');find('View result  ›')
visible=tree()
history_actions=[n for n in visible.iter('node') if n.get('text')=='History']
assert len(history_actions)==2, 'Both games must expose history without scrolling'
ys=[]
for n in history_actions:
 x,y,r,b=map(int,re.findall(r'\d+',n.get('bounds')))
 assert 0<y<b<2350 and b-y>=100, n.attrib
 ys.append(y)
assert 0<ys[1]-ys[0]<800, ys
capture('home')
for game in ['Set for Life','Weekday Windfall']:
 idx=int(game=='Weekday Windfall')
 nodes=[n for n in tree().iter('node') if n.get('text')=='History']
 x,y,r,b=map(int,re.findall(r'\d+',nodes[idx].get('bounds')));adb('shell','input','tap',str((x+r)//2),str((y+b)//2))
 find('Draw history');capture('archive'+str(idx));tap('View result  ›');find('WINNING NUMBERS');find('Your lines');capture('result'+str(idx))
 tap('‹  Back');tap('‹  Back')
