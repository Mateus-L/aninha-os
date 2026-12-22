#!/usr/bin/env python3
"""zipalign minimo em Python: alinha a 4 bytes os dados de entradas STORED (ex.: resources.arsc).

Uso: zipalign.py entrada.apk saida.apk
- Mantem o metodo de compressao de cada entrada.
- A assinatura v1 (JAR) continua valida: ela cobre o conteudo descomprimido de cada arquivo,
  nao os bytes do container.
"""
import sys
import zipfile

ALIGN = 4


def main(src: str, dst: str) -> None:
    with zipfile.ZipFile(src) as zin, zipfile.ZipFile(dst, "w") as zout:
        for info in zin.infolist():
            data = zin.read(info.filename)
            new = zipfile.ZipInfo(info.filename, date_time=info.date_time)
            new.compress_type = info.compress_type
            new.external_attr = info.external_attr
            new.create_system = info.create_system
            extra = b""
            if info.compress_type == zipfile.ZIP_STORED:
                # offset dos dados = posicao do header local + 30 + len(nome) + len(extra)
                header_end = zout.fp.tell() + 30 + len(info.filename.encode("utf-8"))
                pad = (ALIGN - header_end % ALIGN) % ALIGN
                extra = b"\x00" * pad
            new.extra = extra
            zout.writestr(new, data)
    # verificacao: todo STORED alinhado
    with zipfile.ZipFile(dst) as z:
        for info in z.infolist():
            if info.compress_type == zipfile.ZIP_STORED:
                off = info.header_offset + 30 + len(info.filename.encode("utf-8")) + len(info.extra)
                if off % ALIGN:
                    raise SystemExit(f"desalinhado: {info.filename} @ {off}")


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
