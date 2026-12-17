import os
import hashlib
from PIL import Image

def scan(folder):
    os.makedirs("results/Thumbnails", exist_ok=True)

    for root, dirs, files in os.walk(folder):
        for name in files:
            path = os.path.join(root, name)

            try:
                with Image.open(path) as img:
                    print("اسم الصورة:", name)
                    print("الصيغة:", img.format)
                    print("الأبعاد:", img.size)
                    print("الحجم:", os.path.getsize(path))
                    print("MD5:", hashlib.md5(
                        open(path, "rb").read()
                    ).hexdigest())
                    print("-------------------")

            except Exception:
                continue

if __name__ == "__main__":
    folder = input("Thumbnails folder: ").strip()
    scan(folder)
