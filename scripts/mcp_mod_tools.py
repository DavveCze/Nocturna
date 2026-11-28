#!/usr/bin/env python3
"""
Nocturna Mod Tools - MCP Server
Poskytuje specializované nástroje pro ověřování textur, JSON datapacků a bezpečné čtení legacy assetů.
"""

import json
import os
import sys
from pathlib import Path
from PIL import Image
from mcp.server.mcpserver import MCPServer

server = MCPServer("nocturna-mod-tools")

LEGACY_ROOT = Path("/home/david/Projekty/Nocturna-dev/legacy").resolve()
PROJECT_ROOT = Path("/home/david/Projekty/Nocturna-dev/nocturna").resolve()

@server.tool()
def validate_minecraft_texture(file_path: str) -> str:
    """Ověří, zda je PNG textura platná pro Minecraft (rozměry násobky 16, čtvercový poměr nebo .mcmeta animace)."""
    p = Path(file_path)
    if not p.is_absolute():
        p = PROJECT_ROOT / p
    
    if not p.exists():
        return f"CHYBA: Soubor {p} neexistuje."
    
    if p.suffix.lower() != ".png":
        return f"CHYBA: Soubor {p} není PNG."
    
    try:
        with Image.open(p) as img:
            w, h = img.size
            mode = img.mode
            
            issues = []
            if w <= 0 or h <= 0:
                issues.append("Neplatné nulové rozměry.")
            
            if w % 16 != 0:
                issues.append(f"Šířka {w}px není násobkem 16.")
            
            if h % 16 != 0:
                issues.append(f"Výška {h}px není násobkem 16.")
            
            # Pokud je výška větší než šířka, jde pravděpodobně o animovaný sprite sheet
            mcmeta = p.with_suffix(".png.mcmeta")
            is_animation = h > w and (h % w == 0)
            if is_animation and not mcmeta.exists():
                issues.append(f"Textura má poměr pro animaci ({w}x{h}), ale chybí doprovodný soubor {mcmeta.name}!")
            
            status = "VALIDNÍ" if not issues else "NEVALIDNÍ"
            result = {
                "status": status,
                "file": str(p),
                "width": w,
                "height": h,
                "mode": mode,
                "is_animation": is_animation,
                "has_mcmeta": mcmeta.exists(),
                "issues": issues
            }
            return json.dumps(result, indent=2, ensure_ascii=False)
    except Exception as e:
        return f"CHYBA při čtení obrázku: {e}"

@server.tool()
def validate_minecraft_json(file_path: str) -> str:
    """Zvaliduje syntaxi a základní strukturu Minecraft JSON souboru (recept, tag, loot table, model)."""
    p = Path(file_path)
    if not p.is_absolute():
        p = PROJECT_ROOT / p
        
    if not p.exists():
        return f"CHYBA: Soubor {p} neexistuje."
        
    try:
        with open(p, "r", encoding="utf-8") as f:
            data = json.load(f)
            
        warnings = []
        # Detekce typu souboru podle složky
        posix = p.as_posix()
        if "/tags/" in posix:
            if "values" not in data:
                warnings.append("Tag JSON obvykle vyžaduje pole 'values'.")
        elif "/recipes/" in posix:
            if "type" not in data:
                warnings.append("Recept JSON vyžaduje pole 'type'.")
        elif "/models/" in posix:
            if "parent" not in data and "textures" not in data and "elements" not in data:
                warnings.append("Model JSON obvykle vyžaduje 'parent', 'textures' nebo 'elements'.")
                
        result = {
            "status": "VALIDNÍ" if not warnings else "VAROVÁNÍ",
            "file": str(p),
            "keys": list(data.keys()) if isinstance(data, dict) else "array",
            "warnings": warnings
        }
        return json.dumps(result, indent=2, ensure_ascii=False)
    except json.JSONDecodeError as e:
        return json.dumps({"status": "NEVALIDNÍ_JSON", "file": str(p), "error": str(e)}, indent=2)
    except Exception as e:
        return f"CHYBA: {e}"

@server.tool()
def inspect_legacy_asset(relative_path: str) -> str:
    """Bezpečně a striktně READ-ONLY zkontroluje asset v legacy/ (např. 'Supernaturals/src/main/resources/assets/...')."""
    target = (LEGACY_ROOT / relative_path).resolve()
    
    # Bezpečnostní pojistka: cesta musí zůstat uvnitř LEGACY_ROOT
    if not str(target).startswith(str(LEGACY_ROOT)):
        return "CHYBA: Cesta směřuje mimo složku legacy."
        
    if not target.exists():
        return f"Asset nenalezen: {target}"
        
    info = {
        "exists": True,
        "is_dir": target.is_dir(),
        "size_bytes": target.stat().st_size if target.is_file() else None,
        "path": str(target)
    }
    if target.is_file() and target.suffix.lower() == ".png":
        try:
            with Image.open(target) as img:
                info["dimensions"] = f"{img.size[0]}x{img.size[1]}"
                info["mode"] = img.mode
        except Exception:
            pass
            
    return json.dumps(info, indent=2, ensure_ascii=False)

if __name__ == "__main__":
    server.run(transport="stdio")
