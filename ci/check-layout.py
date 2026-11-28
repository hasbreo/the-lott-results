import subprocess as sp, xml.etree.ElementTree as ET, re, time, pathlib, base64
def adb(*args): return sp.check_output(['adb',*args])
def tree():
 adb('shell','uiautomator','dump','/sdcard/ui.xml')
 return ET.fromstring(adb('exec-out','cat','/sdcard/ui.xml'))
def find(label):
 for retry in range(15):
  for node in tree().iter('node'):
   if node.get('text','').casefold()==label.casefold():return node
  time.sleep(1)
 raise AssertionError((label,[n.get('text') for n in tree().iter('node') if n.get('text')]))
def bounds(node):
 return [int(value) for value in re.findall(r'\d+',node.get('bounds'))]
def tap_node(node):
 x,y,r,b=bounds(node)
 adb('shell','input','tap',str((x+r)//2),str((y+b)//2))
 time.sleep(.5)
def tap(label):
 tap_node(find(label))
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
 find('Draw history');capture('archive'+str(idx));tap('View result  ›');find('WINNING NUMBERS');find('Your lines')
 nodes=list(tree().iter('node'))
 labels={n.get('text'):bounds(n)[1] for n in nodes if n.get('text') in ('WINNING NUMBERS','SUPPLEMENTARIES','Your lines')}
 winning=[int(n.get('text')) for n in nodes if n.get('text','').isdigit() and labels['WINNING NUMBERS']<bounds(n)[1]<labels['SUPPLEMENTARIES']]
 supps=[int(n.get('text')) for n in nodes if n.get('text','').isdigit() and labels['SUPPLEMENTARIES']<bounds(n)[1]<labels['Your lines']]
 count=7 if idx==0 else 6
 assert len(winning)==count and len(supps)==2, (winning,supps)
 misses=[n for n in range(1,45) if n not in winning+supps]
 line=[winning[0],supps[0]]+misses[:count-2]
 tap('Edit')
 find('Saved lines')
 tap_node(next(n for n in tree().iter('node') if n.get('class')=='android.widget.EditText'))
 adb('shell','input','text','%s'.join(map(str,line)))
 tap('Save')
 find('1 main · 1 supp')
 descriptions={n.get('content-desc') for n in tree().iter('node')}
 assert str(winning[0])+', winning match' in descriptions, descriptions
 assert str(supps[0])+', supplementary match' in descriptions, descriptions
 capture('result'+str(idx))
 tap('‹  Back');tap('‹  Back')
