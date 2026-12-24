"""追加の個人火器の契約。寸法・照準線・取付点はビルダーの実測から作る。"""
from gun_table import GUNS
from models.guns_extra import make

SPECS = {}
for _id in GUNS:
    _m, _mounts, _sight = make(_id)
    _lo, _hi = _m.bounds()
    _w = _hi - _lo
    SPECS[_id] = dict(kind="gun", dims=[round(float(_w[2]), 3), round(float(_w[0]), 3), round(float(_w[1]), 3)],
                      sight=_sight, muzzle=round(float(-_mounts["muzzle"][1]), 3), mounts=_mounts)
