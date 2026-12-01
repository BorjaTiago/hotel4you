# Supplier stock file format (RF-28)

A supplier sends an XML file or a JSON file with the delivery. Hotel staff or the manager loads it. The statement has no example file, so the team defines the format (Q-10). The JSON file follows the same rules as the XML file (statement update 2026-11-06). The JSON field names are the same as the XML element names until the teacher answers Q-59.

The extension of the file name gives the format: `.xml` or `.json`, case is not important. Another extension is refused. Save the file as UTF-8.

## XML

```xml
<?xml version="1.0" encoding="UTF-8"?>
<delivery>
  <supplier>Têxteis do Norte</supplier>
  <items>
    <item>
      <name>Toalha de banho</name>
      <unit>unidade</unit>
      <quantity>40</quantity>
    </item>
    <item>
      <name>Champô</name>
      <unit>frasco</unit>
      <quantity>12</quantity>
    </item>
  </items>
</delivery>
```

- The root element is `delivery`. It has one `supplier` and one `items`.
- `items` has one or more `item`. Each `item` has one `name`, one `unit` and one `quantity`.
- A DOCTYPE is refused. Other elements are ignored.

## JSON

```json
{
  "supplier": "Têxteis do Norte",
  "items": [
    {"name": "Toalha de banho", "unit": "unidade", "quantity": 40},
    {"name": "Champô", "unit": "frasco", "quantity": 12}
  ]
}
```

- The file is one JSON object with `supplier` (text) and `items` (a list with one or more objects).
- Each object has `name`, `unit` and `quantity`. The quantity is a whole number, for example `40` or `"40"`.
- The file must be strict JSON: double quotes, no comments, no text after the object. Other fields are ignored.

## Rules for both formats

| Field | Rule |
|-------|------|
| supplier | 1 to 100 characters, spaces at the start and end are removed |
| name | 1 to 100 characters. The item is found by name in the catalogue, case is not important |
| unit | 1 to 20 characters. Used only when the item is new. A known item keeps its unit |
| quantity | whole number from 1 to 32767 |

- An item that is not in the catalogue is created with the unit of the file and stock 0, then the quantity is added (Q-10, PR #20 decision).
- One bad item refuses the whole file. The stock does not change.
- A valid file saves, in one transaction, one `stock_imports` row, any new items, one `in` movement per item with the same date and time, and the new stock (`database/v22-create-stock-imports.sql`). A failed save changes nothing.
- The import report is the import with its movements: supplier, time, format, user, items and quantities.

Created by: antonioprmartinho. Updated by: antonioprmartinho. AI use: H4Y-125 and H4Y-126 XML and JSON supplier import by Claude Code (claude-opus-5-5), 2026-11-27. Reviewed by: pending.
