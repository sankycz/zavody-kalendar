"""Grafika pro Google Play: 5 snímků 1080x1920 a hlavní obrázek 1024x500. Spuštění: python3 build.py"""
import pathlib, subprocess
D = pathlib.Path(__file__).resolve().parent
CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
BASE = """<meta charset=utf-8><style>
*{margin:0;box-sizing:border-box}html,body{overflow:hidden}
body{font-family:Roboto,"Helvetica Neue",Arial,sans-serif;color:#fff;position:relative;background:linear-gradient(135deg,#e11d2e,#ff7a18)}
body.noc{background:linear-gradient(135deg,#0b0d14,#3a1020)}
.vlajka{position:absolute;inset:0;opacity:.09;background:conic-gradient(#fff 25%,transparent 0 50%,#fff 0 75%,transparent 0) 0 0/144px 144px}
.tel{position:absolute;border:14px solid #0b0d14;background:#0b0d14;overflow:hidden;box-shadow:0 30px 80px rgba(11,13,20,.45)}
.tel img{display:block;width:100%}
"""
def render(name, w, h, html):
    src = D / f".{name}.html"; src.write_text(html)
    subprocess.run([CHROME, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--force-device-scale-factor=1",
                    f"--window-size={w},{h}", f"--screenshot={D/name}.png", src.as_uri()], check=True, capture_output=True)
    src.unlink()
shots = [("1-seznam", "seznam", "Závody aut v Česku<br>v jednom kalendáři", ""),
         ("2-mapa", "mapa", "Všechny závody<br>na mapě", ""),
         ("3-detail", "detail", "Termín, místo<br>a uzavřené silnice", ""),
         ("4-filtry", "filtry", "Jen disciplíny,<br>které vás baví", ""),
         ("5-tmavy", "tmavy", "I v tmavém<br>režimu", "noc")]
for name, img, title, cls in shots:
    render(name, 1080, 1920, BASE + f"""body{{width:1080px;height:1920px}}h1{{position:absolute;left:70px;right:70px;top:100px;font-size:96px;line-height:1.1;font-weight:800;letter-spacing:-2px}}
.tel{{left:70px;top:420px;width:940px;border-radius:84px 84px 0 0;border-bottom:0}}</style><body class="{cls}"><div class=vlajka></div><h1>{title}</h1><div class=tel><img src="zdroj/{img}.png"></div>""")
render("hlavni-obrazek", 1024, 500, BASE + """body{width:1024px;height:500px}.vlajka{background-size:100px 100px}
h1{position:absolute;left:64px;top:150px;font-size:84px;line-height:1;font-weight:800;letter-spacing:-2px}
p{position:absolute;left:66px;top:262px;width:480px;font-size:32px;line-height:1.3;font-weight:500}
.tel{width:290px;border-width:8px;border-radius:38px;transform:rotate(8deg)}.a{left:610px;top:60px}.b{left:800px;top:130px}</style>
<body><div class=vlajka></div><h1>Závody aut</h1><p>Kalendář a mapa rally,<br>vrchů a okruhů v Česku</p>
<div class="tel a"><img src="zdroj/seznam.png"></div><div class="tel b"><img src="zdroj/mapa.png"></div>""")
