import sqlite3
import os

def inspect(path):
    try:
        path = os.path.abspath(path)
        con = sqlite3.connect(
            "file:" + path + "?mode=ro",
            uri=True
        )
        cur = con.cursor()
        cur.execute(
            "SELECT name FROM sqlite_master WHERE type='table'"
        )
        tables = cur.fetchall()

        print("\nDatabase:", path)
        print("Tables:", len(tables))

        for table in tables:
            name = table[0]
            print("\nTable:", name)
            safe = name.replace('"', '""')
            cur.execute('PRAGMA table_info("' + safe + '")')
            for col in cur.fetchall():
                print("  ", col[1], col[2])

        con.close()
    except Exception as e:
        print("Error:", e)

if __name__ == "__main__":
    path = input("Database file: ").strip()
    inspect(path)
