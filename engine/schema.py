import sqlite3
import os

def inspect(path):
    if not os.path.isfile(path):
        print("File not found")
        return

    con = sqlite3.connect(
        "file:" + os.path.abspath(path) + "?mode=ro",
        uri=True
    )
    cur = con.cursor()

    tables = cur.execute(
        "SELECT name FROM sqlite_master WHERE type='table'"
    ).fetchall()

    for (table,) in tables:
        print("\nTABLE:", table)
        safe = table.replace('"', '""')
        columns = cur.execute(
            'PRAGMA table_info("' + safe + '")'
        ).fetchall()

        for col in columns:
            print("COLUMN:", col[1], "| TYPE:", col[2])

    con.close()

if __name__ == "__main__":
    path = input("Database file: ").strip()
    inspect(path)
