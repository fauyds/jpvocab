import urllib.request, re

req = urllib.request.Request("https://jvocab.com/", headers={"User-Agent": "Mozilla/5.0"})
with urllib.request.urlopen(req) as resp:
    html = resp.read().decode("utf-8", errors="ignore")

print("HTML Content:")
print(html[:3000])

links = re.findall(r'href=["\']?([^"\' >]+)', html)
scripts = re.findall(r'src=["\']?([^"\' >]+)', html)

print("\nLinks:", links)
print("\nScripts:", scripts)
