"""Exact-build DEX verification; independent viewer descriptors only.

DEX table reader adapted from the historical InstaActions diagnostic verifier.
No historical feature-specific targets or behavior are included.
"""

import hashlib
import pathlib
import re
import struct
import zipfile
from functools import cached_property


class Dex:
    def __init__(self, b):
        self.b = b

    def u4(self, o):
        return struct.unpack_from("<I", self.b, o)[0]

    def leb(self, o):
        v = 0
        for i in range(5):
            b = self.b[o]
            o += 1
            v |= (b & 127) << (7 * i)
            if b < 128:
                return v, o
        raise ValueError("uleb")

    @cached_property
    def strings(self):
        n, o = self.u4(56), self.u4(60)
        out = []
        for a in struct.unpack_from("<" + str(n) + "I", self.b, o):
            _, a = self.leb(a)
            out.append(self.b[a : self.b.index(0, a)].decode("utf8", "replace"))
        return out

    @cached_property
    def types(self):
        n, o = self.u4(64), self.u4(68)
        return [
            self.strings[i] for i in struct.unpack_from("<" + str(n) + "I", self.b, o)
        ]

    @cached_property
    def protos(self):
        n, o = self.u4(72), self.u4(76)
        t = self.types
        out = []
        for _, r, p in struct.iter_unpack("<III", self.b[o : o + n * 12]):
            a = (
                ""
                if not p
                else "".join(
                    t[i]
                    for i in struct.unpack_from(
                        "<" + str(self.u4(p)) + "H", self.b, p + 4
                    )
                )
            )
            out.append((a, t[r]))
        return out

    @cached_property
    def fields(self):
        n, o = self.u4(80), self.u4(84)
        t = self.types
        s = self.strings
        return [
            (t[c], s[n], t[v])
            for c, v, n in struct.iter_unpack("<HHI", self.b[o : o + 8 * n])
        ]

    @cached_property
    def methods(self):
        n, o = self.u4(88), self.u4(92)
        t = self.types
        s = self.strings
        return [
            (t[c], s[n], *self.protos[p])
            for c, p, n in struct.iter_unpack("<HHI", self.b[o : o + n * 8])
        ]

    def defs(self):
        n, o = self.u4(96), self.u4(100)
        for c, f, s, _, _, _, p, _ in struct.iter_unpack("<8I", self.b[o : o + 32 * n]):
            if not p:
                continue
            sizes = []
            for i in range(4):
                v, p = self.leb(p)
                sizes.append(v)
            fs = []
            for k in sizes[:2]:
                idx = 0
                for i in range(k):
                    v, p = self.leb(p)
                    idx += v
                    _, p = self.leb(p)
                    fs.append(idx)
            ms = []
            for k in sizes[2:]:
                idx = 0
                for i in range(k):
                    v, p = self.leb(p)
                    idx += v
                    flags, p = self.leb(p)
                    co, p = self.leb(p)
                    ms.append((idx, flags, co))
            yield self.types[c], fs, ms

    def code(self, co):
        return memoryview(self.b)[co + 16 : co + 16 + 2 * self.u4(co + 12)].cast("H")


def width(c, i):
    op = c[i] & 255
    if op == 0:
        k = c[i] >> 8
        if k == 1:
            return 4 + 2 * c[i + 1]
        if k == 2:
            return 2 + 4 * c[i + 1]
        if k == 3:
            return 4 + (c[i + 1] * (c[i + 2] | c[i + 3] << 16) + 1) // 2
        return 1
    if (
        op
        in (
            2,
            5,
            8,
            0x13,
            0x15,
            0x16,
            0x19,
            0x1A,
            0x1C,
            0x1F,
            0x20,
            0x22,
            0x23,
            0x29,
            0xFE,
            0xFF,
        )
        or 0x2D <= op <= 0x3D
        or 0x44 <= op <= 0x6D
        or 0x90 <= op <= 0xAF
        or 0xD0 <= op <= 0xE2
    ):
        return 2
    if (
        op
        in (3, 6, 9, 0x14, 0x17, 0x1B, 0x24, 0x25, 0x26, 0x2A, 0x2B, 0x2C, 0xFC, 0xFD)
        or 0x6E <= op <= 0x72
        or 0x74 <= op <= 0x78
    ):
        return 3
    if op == 0x18:
        return 5
    if op in (0xFA, 0xFB):
        return 4
    return 1


def refs(c):
    i = 0
    while i < len(c):
        op = c[i] & 255
        w = width(c, i)
        if i + w > len(c):
            raise ValueError("width")
        if op == 0x1A:
            yield i, "s", c[i + 1]
        elif op == 0x1B:
            yield i, "s", c[i + 1] | c[i + 2] << 16
        elif 0x52 <= op <= 0x6D:
            yield i, "f", c[i + 1]
        elif 0x6E <= op <= 0x72 or 0x74 <= op <= 0x78 or op in (0xFA, 0xFB):
            yield i, "m", c[i + 1]
        elif op == 0x14:
            yield i, "int", c[i + 1] | c[i + 2] << 16
        i += w


import argparse
import json

ROOT = pathlib.Path(__file__).resolve().parents[1]
PIN = "373badf9a5c4c21968778a233ba590c5e2d240389c97c56de0ae563bc9c44846"
SIZE = 258786583
PAGER = "LX/09Tw;"
VP = "Landroidx/viewpager2/widget/ViewPager2;"
STORY = "Linstagram/features/stories/fragment/ReelViewerFragment;"
ITEM = "Lcom/instagram/model/reels/ReelItem;"
VIEW = "Landroid/view/View;"
TARGETS = {
    (PAGER, "Dz0", "I", VIEW),
    (PAGER, "BbI", "", "I"),
    (PAGER, "BcL", "", VIEW),
    (STORY, "FOC", ITEM + "LX/0aA7;", "V"),
    (STORY, "BbJ", "", ITEM),
}
FIELDS = {(PAGER, "A0H", VP), (VP, "A00", "I")}


def verify(apk):
    if apk.stat().st_size != SIZE:
        raise ValueError("APK size differs")
    with apk.open("rb") as stream:
        if hashlib.file_digest(stream, "sha256").hexdigest() != PIN:
            raise ValueError("APK SHA-256 differs")
    records = {}
    fields = set()
    with zipfile.ZipFile(apk) as archive:
        names = [n for n in archive.namelist() if re.fullmatch(r"classes\d*\.dex", n)]
        if len(names) != 32 or len(set(names)) != 32 or archive.testzip() is not None:
            raise ValueError("DEX inventory differs")
        for name in names:
            dex = Dex(archive.read(name))
            for owner, fs, methods in dex.defs():
                if owner not in {PAGER, VP, STORY}:
                    continue
                fields.update(dex.fields[i] for i in fs if dex.fields[i] in FIELDS)
                for idx, flags, offset in methods:
                    method = dex.methods[idx]
                    if method not in TARGETS:
                        continue
                    if method in records or not offset or flags & 8:
                        raise ValueError("ambiguous or static method")
                    code = dex.code(offset)
                    references = list(refs(code))
                    field_refs = {
                        dex.fields[v] for _, kind, v in references if kind == "f"
                    }
                    string_refs = {
                        dex.strings[v] for _, kind, v in references if kind == "s"
                    }
                    method_refs = {
                        dex.methods[v] for _, kind, v in references if kind == "m"
                    }
                    if method[1] == "Dz0" and not (
                        (PAGER, "A0H", VP) in field_refs
                        and "ClipsViewPagerImpl_getViewAtIndex" in string_refs
                    ):
                        raise ValueError("pager lookup shape differs")
                    if method[1] == "BbI" and not FIELDS <= field_refs:
                        raise ValueError("position field shape differs")
                    if (
                        method[1] == "BcL"
                        and not {(PAGER, "BbI", "", "I"), (PAGER, "Dz0", "I", VIEW)}
                        <= method_refs
                    ):
                        raise ValueError("current view linkage differs")
                    if method[1] == "FOC" and not (
                        "ReelViewerFragment.onCurrentActiveItemBound" in string_refs
                        and (STORY, "BbJ", "", ITEM) in method_refs
                    ):
                        raise ValueError("story binding shape differs")
                    records[method] = {
                        "dex": name,
                        "access": flags,
                        "code_sha256": hashlib.sha256(code.tobytes()).hexdigest(),
                    }
    if set(records) != TARGETS or fields != FIELDS:
        raise ValueError("required method or field absent")
    return {
        "apk_sha256": PIN,
        "apk_size": SIZE,
        "dex_count": 32,
        "methods": [
            dict(signature=list(key), **value) for key, value in sorted(records.items())
        ],
        "fields": [list(field) for field in sorted(fields)],
    }


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--base-apk", required=True, type=pathlib.Path)
    parser.add_argument("--write-inventory", type=pathlib.Path)
    args = parser.parse_args()
    result = verify(args.base_apk)
    if args.write_inventory:
        args.write_inventory.write_text(
            json.dumps(result, indent=2, sort_keys=True) + "\n"
        )
    elif result != json.loads((ROOT / "config/r1c-clean-ig459.json").read_text()):
        raise ValueError("exact DEX fingerprint inventory differs")
    print("INA_R1C_CLEAN_DEX_PASS methods=" + str(len(result["methods"])))
