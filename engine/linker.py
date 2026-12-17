import sqlite3
import os

def link(db_path):
    if not os.path.isfile(db_path):
        print("Database file not found")
        return

    con = sqlite3.connect(
        "file:" + os.path.abspath(db_path) + "?mode=ro",
        uri=True
    )
    cur = con.cursor()

    cur.execute(
        "SELECT name FROM sqlite_master WHERE type='table'"
    )
    tables = [x[0] for x in cur.fetchall()]

    print("Available tables:", tables)
    print("Linking engine ready.")
    print("Next: identify message and media columns.")

    con.close()

if __name__ == "__main__":
    path = input("Database file: ").strip()
    link(path)
