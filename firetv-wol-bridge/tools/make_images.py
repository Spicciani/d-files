"""Genera icona e banner (320x180) per il launcher del Fire TV."""
import sys
from PIL import Image, ImageDraw, ImageFont

out = sys.argv[1]
BG = (18, 24, 38)
ACCENT = (52, 199, 89)
FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"

def power_symbol(d, cx, cy, r, w):
    d.arc([cx - r, cy - r, cx + r, cy + r], start=-50, end=230, fill=ACCENT, width=w)
    d.line([cx, cy - r - w // 2, cx, cy], fill=ACCENT, width=w)

icon = Image.new("RGB", (192, 192), BG)
power_symbol(ImageDraw.Draw(icon), 96, 100, 52, 14)
icon.save(f"{out}/mipmap-xhdpi/ic_launcher.png")

banner = Image.new("RGB", (320, 180), BG)
d = ImageDraw.Draw(banner)
power_symbol(d, 70, 92, 38, 10)
d.text((128, 58), "WoL", font=ImageFont.truetype(FONT, 34), fill=(255, 255, 255))
d.text((128, 100), "Bridge", font=ImageFont.truetype(FONT, 26), fill=ACCENT)
banner.save(f"{out}/drawable/banner.png")
