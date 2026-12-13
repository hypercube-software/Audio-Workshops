#!/usr/bin/env python3
"""
Generate the JVM splash screen of Midi Preset Manager.

The splash is shown by the JVM launcher itself (-splash:), before the application starts, so it
must be a plain image: no JavaFX, no Spring. The PNG has an alpha channel, which lets the card
carry its own soft drop shadow on the bottom-right; the JVM splash window is undecorated and its
bounds are the transparent margins of the image.

The JVM picks the scaled variant of the image from its file name, so the script writes the 1x,
the 150 % and the 200 % versions next to each other:

    splash.png          splash@150pct.png      splash@2x.png

Usage (development only, the PNG files are committed):

    python packaging/splash/generate-splash.py

Requires Pillow and numpy, and the master icon and the Roboto font of the module. The logo
(logo.png) is the artwork of packaging/icons/orbital-midi-2.svg without its tile, so the splash
does not show the rounded badge and its border: the logo sits directly on the card.
"""

from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

HERE = Path(__file__).resolve().parent
PACKAGING = HERE.parent
MODULE = PACKAGING.parent
LOGO = HERE / "logo.png"
FONT = MODULE / "src" / "main" / "resources" / "fonts" / "Roboto-Medium.ttf"

# Geometry of the 1x image: a card floating in a transparent canvas, with room for its shadow.
BASE_WIDTH = 640
BASE_HEIGHT = 340
CARD_X = 24
CARD_Y = 32
CARD_WIDTH = 560
CARD_HEIGHT = 240
CARD_RADIUS = 28

SHADOW_OFFSET = (12, 14)
SHADOW_BLUR = 14
SHADOW_ALPHA = 0.45
BORDER_COLOR = (240, 162, 60, 90)

LOGO_SIZE = 168
LOGO_X = 56
LOGO_Y = CARD_Y + (CARD_HEIGHT - LOGO_SIZE) // 2

TEXT_X = 248
TITLE_CENTER_Y = 134
SUBTITLE_CENTER_Y = 168
TITLE = "MIDI Preset Manager"
SUBTITLE = "Loading…"
TITLE_SIZE = 28
SUBTITLE_SIZE = 15

INK = (233, 238, 248, 255)
AMBER = (240, 162, 60, 255)

# Everything is drawn at this scale and downsampled, so the rounded corners and the text are
# anti-aliased at every output density.
SUPERSAMPLE = 4

# The radial gradient of the application window: black at the bottom right, theme colour at the edge.
GRADIENT_STOPS = (
    (0.00, (0, 0, 0)),
    (0.55, (0, 58, 82)),
    (1.00, (0, 86, 120)),
)


def radial_gradient(width: int, height: int) -> Image.Image:
    """The teal radial gradient of the window, centred on the bottom-right corner."""
    yy, xx = np.mgrid[0:height, 0:width].astype(np.float32)
    distance = np.sqrt(((width - 1 - xx) / width) ** 2 + ((height - 1 - yy) / height) ** 2)
    distance = distance / np.sqrt(2.0)

    pixels = np.zeros((height, width, 3), dtype=np.float32)
    previous_offset, previous_color = GRADIENT_STOPS[0]
    for offset, color in GRADIENT_STOPS[1:]:
        segment = (distance >= previous_offset) & (distance <= offset)
        ratio = np.clip((distance - previous_offset) / (offset - previous_offset), 0.0, 1.0)
        for channel in range(3):
            start = previous_color[channel]
            end = color[channel]
            pixels[..., channel] = np.where(segment, start + (end - start) * ratio, pixels[..., channel])
        previous_offset, previous_color = offset, color
    return Image.fromarray(np.dstack([pixels, np.full((height, width, 1), 255)]).astype(np.uint8))


def render() -> Image.Image:
    scale = SUPERSAMPLE
    width, height = BASE_WIDTH * scale, BASE_HEIGHT * scale
    canvas = Image.new("RGBA", (width, height), (0, 0, 0, 0))

    card_x, card_y = CARD_X * scale, CARD_Y * scale
    card_width, card_height = CARD_WIDTH * scale, CARD_HEIGHT * scale
    radius = CARD_RADIUS * scale

    # Drop shadow: the blurred silhouette of the card, moved to the bottom right. The card covers
    # the top-left part of the blur, so only the bottom-right shadow remains visible.
    offset_x, offset_y = SHADOW_OFFSET[0] * scale, SHADOW_OFFSET[1] * scale
    shadow_mask = Image.new("L", (width, height), 0)
    ImageDraw.Draw(shadow_mask).rounded_rectangle(
        [card_x + offset_x, card_y + offset_y, card_x + card_width + offset_x, card_y + card_height + offset_y],
        radius=radius,
        fill=255,
    )
    shadow_mask = shadow_mask.filter(ImageFilter.GaussianBlur(SHADOW_BLUR * scale))
    shadow = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    shadow.putalpha(shadow_mask.point(lambda value: int(value * SHADOW_ALPHA)))
    canvas.alpha_composite(shadow)

    # Card: the window gradient, clipped by the rounded rectangle, with a thin amber border.
    card = radial_gradient(card_width, card_height)
    card_mask = Image.new("L", (card_width, card_height), 0)
    ImageDraw.Draw(card_mask).rounded_rectangle([0, 0, card_width - 1, card_height - 1], radius=radius, fill=255)
    card.putalpha(card_mask)
    ImageDraw.Draw(card).rounded_rectangle(
        [0, 0, card_width - 1, card_height - 1], radius=radius, outline=BORDER_COLOR, width=scale
    )
    canvas.alpha_composite(card, (card_x, card_y))

    # Logo: the orbital artwork without the tile of the application icon.
    logo = Image.open(LOGO).convert("RGBA")
    logo_width = round(LOGO_SIZE * logo.width / logo.height)
    logo = logo.resize((logo_width * scale, LOGO_SIZE * scale), Image.LANCZOS)
    canvas.alpha_composite(logo, (LOGO_X * scale, LOGO_Y * scale))

    # Wordmark.
    title_font = ImageFont.truetype(str(FONT), TITLE_SIZE * scale)
    subtitle_font = ImageFont.truetype(str(FONT), SUBTITLE_SIZE * scale)
    draw = ImageDraw.Draw(canvas)
    draw.text((TEXT_X * scale, TITLE_CENTER_Y * scale), TITLE, font=title_font, fill=INK, anchor="lm")
    draw.text((TEXT_X * scale, SUBTITLE_CENTER_Y * scale), SUBTITLE, font=subtitle_font, fill=AMBER, anchor="lm")

    # The title must stay inside the card, whatever the font metrics of the machine.
    available = (CARD_X + CARD_WIDTH - 40) * scale - TEXT_X * scale
    title_width = draw.textlength(TITLE, font=title_font)
    if title_width > available:
        raise SystemExit(f"The title is too wide: {title_width:.0f} px > {available:.0f} px")

    return canvas


def main() -> None:
    master = render()
    for factor, name in ((1.0, "splash.png"), (1.5, "splash@150pct.png"), (2.0, "splash@2x.png")):
        size = (round(BASE_WIDTH * factor), round(BASE_HEIGHT * factor))
        image = master.resize(size, Image.LANCZOS)
        image.save(HERE / name, optimize=True)
        print(f"{name}: {size[0]}x{size[1]}, {image.size}, {(HERE / name).stat().st_size} bytes")


if __name__ == "__main__":
    main()
