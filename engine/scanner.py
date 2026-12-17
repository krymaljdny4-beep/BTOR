import os
import sys
import hashlib
import csv

def identify(path):
    with open(path, "rb") as f:
        h = f.read(64)

    if h.startswith(b"SQLite format 3"):
        return "SQLite Database"
    if h.startswith(b"\xff\xd8\xff"):
        return "JPEG Image"
    if h.startswith(b"\x89PNG"):
        return "PNG Image"
    if h.startswith((b"GIF87a", b"GIF89a")):
        return "GIF Image"
    if h.startswith(b"RIFF") and h[8:12] == b"WEBP":
        return "WEBP Image"
    if h.startswith(b"PK\x03\x04"):
        return "ZIP Archive"
    if h.startswith(b"%PDF"):
        return "PDF Document"
    if h[4:8] == b"ftyp":
        return "MP4 / Media"
    if h.startswith(b"ID3"):
        return "MP3 Audio"
    if h.startswith(b"\x1a\x45\xdf\xa3"):
        return "MKV Video"
    return "Unknown / Other"

def scan(path):
    total = 0
    errors = 0
    report = []

    print("\nBTOR - Full Storage Scan\n")

    for root, dirs, files in os.walk(path):
        dirs[:] = [d for d in dirs if d not in ("Android/data", "Android/obb")]
        for name in files:
            full = os.path.join(root, name)
            try:
                size = os.path.getsize(full)
                md5 = hashlib.md5()
                with open(full, "rb") as f:
                    for chunk in iter(lambda: f.read(1024 * 1024), b""):
                        md5.update(chunk)

                kind = identify(full)
                total += 1
                row = [name, full, kind, size, md5.hexdigest()]
                report.append(row)
                print(f"{total} | {name} | {kind} | {size} bytes")
            except Exception as e:
                errors += 1
                print(f"Skipped: {name} | {e}")

    os.makedirs("results", exist_ok=True)
    output = "results/BTOR_Full_Scan.csv"

    with open(output, "w", newline="", encoding="utf-8-sig") as f:
        writer = csv.writer(f)
        writer.writerow(["File Name", "Path", "Type", "Size", "MD5"])
        writer.writerows(report)

    print("\nScan finished")
    print("Files scanned:", total)
    print("Errors:", errors)
    print("Report:", output)

if __name__ == "__main__":
    target = sys.argv[1] if len(sys.argv) > 1 else input("Folder to scan: ").strip()
    scan(target)
