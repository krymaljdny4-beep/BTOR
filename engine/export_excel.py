from openpyxl import Workbook
from openpyxl.styles import Font, PatternFill, Alignment
import os

def export(rows, output="results/BTOR_Report.xlsx"):
    os.makedirs("results", exist_ok=True)

    wb = Workbook()
    ws = wb.active
    ws.title = "نتائج الربط"

    headers = [
        "اسم الصورة",
        "المرسل",
        "تاريخ الإرسال",
        "نوع العملية",
        "درجة المطابقة"
    ]
    ws.append(headers)

    for row in rows:
        ws.append(row)

    for cell in ws[1]:
        cell.font = Font(bold=True)
        cell.alignment = Alignment(horizontal="center")

    widths = [30, 25, 25, 18, 20]
    for i, width in enumerate(widths, 1):
        ws.column_dimensions[
            ws.cell(1, i).column_letter
        ].width = width

    wb.save(output)
    print("Excel report saved:", output)

if __name__ == "__main__":
    sample = [[
        "test_image.jpg",
        "Test Contact",
        "2026-12-16 10:00",
        "غير محدد",
        "بيانات تجريبية"
    ]]
    export(sample)
