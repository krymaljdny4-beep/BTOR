import tkinter as tk
from tkinter import ttk

root = tk.Tk()
root.title("BTOR")
root.geometry("360x600")
root.configure(bg="#101820")

title = tk.Label(
    root,
    text="BTOR",
    font=("Arial", 30, "bold"),
    bg="#101820",
    fg="white"
)
title.pack(pady=35)

subtitle = tk.Label(
    root,
    text="الفحص الشامل للهاتف",
    font=("Arial", 16),
    bg="#101820",
    fg="white"
)
subtitle.pack(pady=15)

scan_button = tk.Button(
    root,
    text="ابدأ الفحص الشامل",
    font=("Arial", 17, "bold"),
    bg="#1687A7",
    fg="white",
    padx=20,
    pady=15
)
scan_button.pack(pady=35)

status = tk.Label(
    root,
    text="جاهز للفحص",
    font=("Arial", 13),
    bg="#101820",
    fg="white"
)
status.pack(pady=20)

root.mainloop()
o

