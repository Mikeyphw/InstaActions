"""Fingerprint only the exact, attested MID01 media binding sites."""
import argparse
import hashlib
import json
import pathlib
import re
import zipfile

from verify_r1c_clean_dex import ITEM, PIN, SIZE, STORY, VIEW, Dex, refs

ROOT = pathlib.Path(__file__).resolve().parents[1]
RV = 'Landroidx/recyclerview/widget/RecyclerView;'
HOLDER = 'LX/0Ayv;'
BASE = 'LX/06n9;'
MODEL = 'LX/04eU;'
MEDIA = 'LX/06za;'
COMPONENT = 'LX/0B3o;'
FIELDS = {
    ('LX/04gm;', 'A00', BASE), (BASE, 'A0I', VIEW), (BASE, 'A0D', RV),
    (BASE, 'A00', 'I'), (BASE, 'A05', 'I'), (BASE, 'A06', 'I'),
    (HOLDER, 'A01', MODEL), (HOLDER, 'A08', 'LX/0RAE;'),
    (COMPONENT, 'A00', MODEL), (COMPONENT, 'A0D', VIEW),
    (MODEL, 'A0g', MEDIA), (MODEL, 'A0c', 'LX/0Nfv;'),
    (MODEL, 'A0e', 'LX/00i3;'), (MODEL, 'A0h', 'Lcom/instagram/model/mediatype/MediaType;'),
    (ITEM, 'A1B', MEDIA),
    (STORY, 'mViewRoot', 'Lcom/instagram/common/ui/widget/touchinterceptorlayout/TouchInterceptorFrameLayout;'),
}
SHAPES = {
    ('LX/09RN;', 'A0j', HOLDER + 'LX/09TM;', 'V'): {(HOLDER, 'A01', MODEL), (COMPONENT, 'A00', MODEL)},
    ('LX/09RN;', 'A0i', HOLDER, 'V'): {(HOLDER, 'A01', MODEL), (COMPONENT, 'A00', MODEL)},
    (RV, 'A0j', VIEW, BASE): {('LX/04gm;', 'A00', BASE)},
    (RV, 'A0a', BASE, 'I'): {(BASE, 'A00', 'I')},
    (MODEL, 'A0K', '', MEDIA): {(MODEL, 'A0g', MEDIA), (MODEL, 'A0c', 'LX/0Nfv;')},
    (ITEM, 'CWD', '', MEDIA): {(ITEM, 'A1B', MEDIA)},
    (STORY, 'FOC', ITEM + 'LX/0aA7;', 'V'): set(),
    (STORY, 'BbJ', '', ITEM): set(),
    ('LX/05xg;', 'A0D', 'Lcom/instagram/common/session/UserSession;', ITEM): set(),
}
CALLS = {
    (STORY, 'FOC', ITEM + 'LX/0aA7;', 'V'): {(STORY, 'BbJ', '', ITEM)},
    (STORY, 'BbJ', '', ITEM): {('LX/05xg;', 'A0D', 'Lcom/instagram/common/session/UserSession;', ITEM)},
}


def verify(apk):
    with apk.open('rb') as stream:
        if apk.stat().st_size != SIZE or hashlib.file_digest(stream, 'sha256').hexdigest() != PIN:
            raise ValueError('APK identity differs')
    fields, records = set(), {}
    owners = {f[0] for f in FIELDS} | {m[0] for m in SHAPES}
    with zipfile.ZipFile(apk) as archive:
        names = [n for n in archive.namelist() if re.fullmatch(r'classes\d*\.dex', n)]
        if len(names) != 32 or len(set(names)) != 32:
            raise ValueError('DEX inventory differs')
        for name in names:
            dex = Dex(archive.read(name))
            for owner, fs, methods in dex.defs():
                if owner not in owners:
                    continue
                fields.update(dex.fields[i] for i in fs if dex.fields[i] in FIELDS)
                for idx, flags, offset in methods:
                    signature = dex.methods[idx]
                    if signature not in SHAPES:
                        continue
                    if signature in records or not offset or flags & 8:
                        raise ValueError('ambiguous or static method')
                    code = dex.code(offset)
                    references = list(refs(code))
                    field_refs = {dex.fields[v] for _, kind, v in references if kind == 'f'}
                    method_refs = {dex.methods[v] for _, kind, v in references if kind == 'm'}
                    if not SHAPES[signature] <= field_refs or not CALLS.get(signature, set()) <= method_refs:
                        raise ValueError(f'binding shape differs: {signature}')
                    records[signature] = {'dex': name, 'access': flags, 'code_sha256': hashlib.sha256(code.tobytes()).hexdigest()}
    if fields != FIELDS or set(records) != set(SHAPES):
        raise ValueError(f'binding inventory incomplete: {FIELDS-fields}, {set(SHAPES)-set(records)}')
    return {'apk_sha256': PIN, 'apk_size': SIZE, 'dex_count': 32,
            'fields': [list(f) for f in sorted(fields)],
            'methods': [dict(signature=list(k), **v) for k, v in sorted(records.items())]}


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--base-apk', required=True, type=pathlib.Path)
    parser.add_argument('--write-inventory', type=pathlib.Path)
    args = parser.parse_args()
    result = verify(args.base_apk)
    if args.write_inventory:
        args.write_inventory.write_text(json.dumps(result, indent=2, sort_keys=True) + '\n')
    elif result != json.loads((ROOT / 'config/r1c-mid-ig459.json').read_text()):
        raise ValueError('exact DEX binding fingerprints differ')
    print(f'INA_R1C_MID_DEX_PASS methods={len(result["methods"])} fields={len(result["fields"])}')
