from pathlib import Path
import qrcode
from PIL import Image, ImageDraw, ImageFont

output_dir = Path(__file__).resolve().parent / "qr_codes"
output_dir.mkdir(parents=True, exist_ok=True)

machines = [
    {
        "id": "CNC-MILL-5X-04",
        "qr": "MECHASTRA:MACHINE:CNC-MILL-5X-04",
        "name": "5-Axis CNC Milling Center",
        "model": "HAAS VF-4SS Super-Speed",
        "bay": "Bay 4, Workshop C"
    },
    {
        "id": "HYD-PRESS-800T",
        "qr": "MECHASTRA:MACHINE:HYD-PRESS-800T",
        "name": "800-Ton Hydraulic Press",
        "model": "Schuler HP-800-DualRam",
        "bay": "Bay 1, Heavy Stamping Yard"
    },
    {
        "id": "ROBOT-WELD-6AX",
        "qr": "MECHASTRA:MACHINE:ROBOT-WELD-6AX",
        "name": "6-Axis Robotic Arc Welder",
        "model": "KUKA KR-CYBERTECH-ARC",
        "bay": "Bay 7, Automated Line"
    }
]

for m in machines:
    qr = qrcode.QRCode(
        version=2,
        error_correction=qrcode.constants.ERROR_CORRECT_H,
        box_size=10,
        border=3,
    )
    qr.add_data(m["qr"])
    qr.make(fit=True)

    qr_img = qr.make_image(fill_color="#0B192C", back_color="white").convert('RGB')
    w, h = qr_img.size

    # Add Industrial Asset Card Header & Footer around QR
    card_w = w + 60
    card_h = h + 150
    card = Image.new("RGB", (card_w, card_h), color="#FFFFFF")
    draw = ImageDraw.Draw(card)

    # Draw border in Industrial Navy & Safety Orange top bar
    draw.rectangle([0, 0, card_w-1, card_h-1], outline="#0B192C", width=3)
    draw.rectangle([0, 0, card_w-1, 40], fill="#0B192C")
    draw.rectangle([0, 36, card_w-1, 42], fill="#FF6500")

    # Header text
    draw.text((15, 10), "MECHASTRA INDUSTRIAL ASSET", fill="#FFFFFF")
    draw.text((card_w - 70, 10), "VERIFIED", fill="#FF6500")

    # Paste QR Code in center
    card.paste(qr_img, (30, 55))

    # Footer details
    draw.text((30, h + 65), f"ID: {m['id']}", fill="#0B192C")
    draw.text((30, h + 85), f"NAME: {m['name']}", fill="#1E3E62")
    draw.text((30, h + 105), f"MODEL: {m['model']}", fill="#6B7A90")
    draw.text((30, h + 125), f"LOCATION: {m['bay']}", fill="#FF6500")

    out_file = output_dir / f"{m['id']}.png"
    card.save(out_file)
    print(f"Generated QR tag: {out_file}")

print("All QR codes successfully generated!")

