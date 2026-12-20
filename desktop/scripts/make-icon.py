"""Draw the existing code-native H brand mark at Windows icon resolutions."""
from pathlib import Path
from PIL import Image, ImageDraw

target = Path(__file__).resolve().parents[1] / 'assets'
target.mkdir(exist_ok=True)
image = Image.new('RGBA', (256, 256), (0, 0, 0, 0))
draw = ImageDraw.Draw(image)
draw.rounded_rectangle((8, 8, 248, 248), radius=65, fill='#1e40af')
draw.rounded_rectangle((70, 62, 98, 194), radius=3, fill='white')
draw.rounded_rectangle((158, 62, 186, 194), radius=3, fill='white')
draw.rectangle((96, 113, 160, 143), fill='white')
image.save(target / 'hoho.ico', sizes=[(16, 16), (24, 24), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)])
image.save(target / 'hoho.png')
