# Supplier stock file format (RF-28)

A supplier sends an XML file or a JSON file in the `Order` format with the delivery (H4Y-195). The receptionist or the manager loads it. Both formats use the same field names and validation rules.

The extension of the file name gives the format: `.xml` or `.json`, case is not important. Another extension is refused. Save the file as UTF-8 (a leading byte order mark is removed).

## XML

```xml
<?xml version="1.0" encoding="UTF-8"?>
<Order>
  <Header>
    <SupplierParty>
      <PartyIdentifier>11PT920</PartyIdentifier>
      <NameAddress>
        <Name>ProductHero</Name>
      </NameAddress>
    </SupplierParty>
  </Header>
  <Line>
    <Product>
      <ProductIdentifier>PZ-1989</ProductIdentifier>
      <ProductDescription>Toalha de banho</ProductDescription>
    </Product>
    <Quantity>
      <Value UOM="Unit">40</Value>
    </Quantity>
    <PricePerUnit>
      <CurrencyValue CurrencyType="EUR">2.51</CurrencyValue>
    </PricePerUnit>
    <MonetaryAdjustment AdjustmentType="Tax">
      <TaxAdjustment>
        <TaxPercent>23</TaxPercent>
      </TaxAdjustment>
    </MonetaryAdjustment>
  </Line>
  <Line>
    <Product>
      <ProductIdentifier>PZ-2040</ProductIdentifier>
      <ProductDescription>Champô</ProductDescription>
    </Product>
    <Quantity>
      <Value UOM="Box">2</Value>
    </Quantity>
    <InformationalQuantity>
      <Value UOM="Unit">24</Value>
    </InformationalQuantity>
    <PricePerUnit>
      <CurrencyValue CurrencyType="EUR">1.80</CurrencyValue>
    </PricePerUnit>
    <MonetaryAdjustment AdjustmentType="Tax">
      <TaxAdjustment>
        <TaxPercent>23</TaxPercent>
      </TaxAdjustment>
    </MonetaryAdjustment>
  </Line>
</Order>
```

- The root element must be `Order`. Another root element is refused (`Formato do ficheiro não suportado. Use o formato Order (Header, SupplierParty, Line).`).
- `Header/SupplierParty` gives the supplier `PartyIdentifier` and `NameAddress/Name`.
- `Order` must have one or more direct `Line` child elements.
- When `Quantity/Value/@UOM` is `Box` (case is not important), the line must include `InformationalQuantity/Value` with `UOM="Unit"` and a positive whole number. The reader converts the line to `Unit` with that count.
- A DOCTYPE and content after the root `Order` element are refused. Other elements are ignored.

## JSON

```json
{
  "Order": {
    "Header": {
      "SupplierParty": {
        "PartyIdentifier": "964070328",
        "NameAddress": {
          "Name": "ProductHero"
        }
      }
    },
    "Line": [
      {
        "Product": {
          "ProductIdentifier": [{"Code": "63279196"}],
          "ProductDescription": "Croissant"
        },
        "Quantity": {
          "Value": {"UOM": "Unit", "Value": 1000}
        },
        "PricePerUnit": {
          "CurrencyValue": {"CurrencyType": "EUR", "Value": 0.25}
        },
        "MonetaryAdjustment": {
          "AdjustmentType": "Tax",
          "TaxAdjustment": {"TaxPercent": 20}
        }
      }
    ]
  }
}
```

- The file must be one JSON object with an `Order` object. Otherwise it is refused (`Formato do ficheiro não suportado. Use o formato Order (Header, SupplierParty, Line).`).
- `Header.SupplierParty` gives `PartyIdentifier` and `NameAddress.Name`.
- `Line` may be one object or a non-empty array of objects.
- `Product.ProductIdentifier` may be one object or an array of objects; the reader takes `Code` from the first element.
- `InformationalQuantity` and `MonetaryAdjustment` may each be one object or an array of objects.
- A number may also be text, for example `"40"`.
- The file must be strict JSON: double quotes, no comments, no text after the root object. Other fields are ignored.

## Rules for both formats

`OrderLineValidator` checks each line before `StockService` checks the catalogue limits:

| Field | Rule |
|-------|------|
| Supplier `Name` | 1 to 100 characters, trimmed. One supplier per file |
| `PartyIdentifier` | Required, trimmed (up to 50 characters in `supplier_item_links`). One supplier party per file |
| `ProductIdentifier` / `Code` | Required, trimmed (up to 50 characters in `supplier_item_links`) |
| `ProductDescription` (item name) | 1 to 100 characters, trimmed |
| `UOM` (unit) | `Unit`, `Box` or `Kilogram` (case is not important); other units are refused. `Box` becomes `Unit` using `InformationalQuantity` (`UOM="Unit"`). `Unit` and `Box` map to `StockUnit.UNIT`; `Kilogram` maps to `StockUnit.KILOGRAM` (H4Y-196). Every line of the same item in a file must use the same unit, and a known item refuses a file line with a different unit |
| `Quantity` (or `Box` count in `Unit`) | Whole number from 1 to 32767 |
| `PricePerUnit` | Valid decimal number; `CurrencyType` must be `EUR`. For `Box` lines, the unit price is `(PricePerUnit * box quantity) / unit count` rounded to 4 decimal places (`HALF_UP`); for `Unit` and `Kilogram` lines, it is saved to 4 decimal places (H4Y-196, H4Y-197) |
| `TaxPercent` | Valid decimal number from 0 to 100 with up to 4 decimal places under `MonetaryAdjustment` with `AdjustmentType="Tax"` (stored as `DECIMAL(7,4)`) |
| `TaxLocation` | Optional text under `TaxAdjustment` (up to 20 characters, trimmed; e.g. `PT`, `FR`, H4Y-197) |
| `OrderNumber` / `OrderDate` | Optional fields under `Header`: `OrderNumber` (up to 50 characters, trimmed) and `OrderDate` (`YYYY-MM-DD` text or `<Year>/<Month>/<Day>`, H4Y-197) |

- Item lookup checks `supplier_item_links` first by `(supplier_party_id, supplier_item_code)` (`database/v25-create-supplier-item-links.sql`). If no link exists, it looks up `items` by name (case is not important).
- An item that is not in the catalogue is created with the unit of the file and stock 0, then the quantity is added (Q-10, PR #20 decision).
- One bad line refuses the whole file. The stock does not change.
- A valid file saves, in one transaction, one `stock_imports` row (with optional `order_number` and `order_date`), any new items, one `in` movement per item with the same date and time and its own `unit_price`, `tax_percent` and `tax_location`, the updated item stock and latest `unit_price`, `tax_percent` and `tax_location` (`database/v22-create-stock-imports.sql`, `database/v32-alter-stock-price-vat-order.sql`) and any new `supplier_item_links` rows (`database/v25-create-supplier-item-links.sql`). When the same item appears more than once in a file, each movement keeps its own price and VAT and the item keeps the last line's values. A failed save changes nothing.
- The import report is the import with its movements: supplier, order number and date, time, format, user, items, quantities, unit price and VAT.

Created by: antonioprmartinho. Updated by: BorjaTiago. AI use: H4Y-125 and H4Y-126 XML and JSON supplier import by Claude Code (claude-opus-5-5), 2026-11-27; docs, Copilot (gemini-4-neon), 2026-12-14; docs, Copilot (gemini-4-neon), 2026-12-17; H4Y-196 stock units (Unit and Kilogram) and H4Y-197 price, VAT and order header docs by Copilot (gemini-4-neon), 2026-12-30. Reviewed by: pending.
