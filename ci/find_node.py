"""Print "x y", the centre of the node of PACKAGE whose text or description is LABEL.

Usage: find_node.py DUMP.xml PACKAGE LABEL      (exit 1 when there is none)
       find_node.py DUMP.xml PACKAGE            (list what the package shows)
"""
import re
import sys
import xml.etree.ElementTree as ET

dump, package, *label = sys.argv[1:]
shown = []
for node in ET.parse(dump).iter("node"):
    if node.get("package") != package:
        continue
    names = {node.get("content-desc"), node.get("text")} - {"", None}
    if label and label[0] in names:
        left, top, right, bottom = map(int, re.findall(r"-?\d+", node.get("bounds")))
        print((left + right) // 2, (top + bottom) // 2)
        sys.exit(0)
    shown += names
if label:
    sys.exit(1)
print(", ".join(shown))
