#!/usr/bin/env python3
# Genera android/app/src/main/assets/app/index.html incrustando las tipografías (sin depender de internet).
import base64,os,sys
here=os.path.dirname(os.path.abspath(__file__))
fonts=os.environ.get("FONTS_DIR",os.path.join(here,"fonts"))
def face(fam,file,w):
    b=base64.b64encode(open(os.path.join(fonts,file),"rb").read()).decode()
    return f"@font-face{{font-family:{fam};font-weight:{w};font-style:normal;font-display:swap;src:url(data:font/woff2;base64,{b}) format('woff2')}}"
css=face("Inter","Inter-latin.woff2","400 700")+"\n"+face("Unbounded","Unbounded-latin.woff2","500 800")
rd=lambda n:open(os.path.join(here,n),encoding="utf-8").read()
src=rd("index.template.html").replace("/*FONTS*/",css).replace("/*EXTRA_CSS*/",rd("extra.css")+"\n"+rd("extra3.css")).replace("<!--EXTRA_JS-->","<script>\n"+rd("extra.js")+"\n</script>\n<script>\n"+rd("extra2.js")+"\n</script>")
out=os.path.join(here,"..","app","src","main","assets","app")
os.makedirs(out,exist_ok=True)
open(os.path.join(out,"index.html"),"w",encoding="utf-8").write(src)
print("index.html:",len(src)//1024,"KB")
