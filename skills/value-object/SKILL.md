---
name: value-object
description: Use the ready-made, self-validating value objects of the Java library value-object (io.joshuasalcedo), such as Email, Money, Iban, PhoneNumber, Country or DomainName, and find them in text, invoices and receipts. Use when code imports io.joshuasalcedo.valueobject, or when plain strings and numbers stand for such values.
---

# value-object

Written for 0.1.0, Java 25. Check the version in the build file first. Until 1.0.0, a minor version may change the API.

```xml
<dependency>
    <groupId>io.joshuasalcedo</groupId>
    <artifactId>value-object</artifactId>
    <version>0.1.0</version>
</dependency>
```

The README of the project may already describe 0.2.0, which moves classes. In 0.1.0: `valueobject.ValueObject`,
`exception.ValueObjectException`, `ocr.Ocr`, `pdf.Pdf`. From 0.2.0: `core.ValueObject`, `core.ValueObjectException`, `extract.Ocr`,
`extract.Pdf`. If an import is not found, look into the jar instead of guessing.

| Package | Types |
|---|---|
| `contact` | Email, PhoneNumber, Link, Address, FullName, Party |
| `financial` | Money, Currency, FiatCurrency, Percentage, PaymentTerms, CardNumber, Iban, Bic, Bill, Invoice, Receipt, LineItem |
| `measurement` | Quantity, Weight, Distance, FileSize, UnitOfMeasure |
| `temporal` | CalendarDate, DateRange, Timestamp, TimeZone, RecurrenceInterval |
| `geo` | Country, Language, PostalCode, Coordinates |
| `identifier` | UniqueId, Slug, Username, JwtToken, TaxId, Gtin |
| `network` | IpAddress, MacAddress, Port, DomainName |

## Every type works the same

```java
Email.parse(" Jane@Example.com ");  // jane@example.com, or ValueObjectException
Email.tryParse(input);              // Optional<Email>, never throws, also not for null
Email.isValid(input);               // boolean

Money price = Money.parse("149.99 USD").add(Money.usd("0.01"));
Money.usd("10.00").allocate(1, 1, 1);            // 3.33, 3.33, 3.34: no cent gets lost
Money.usd("100").percentage(Percentage.parse("12%"));
```

## Rules

- Turn text into a value object at the edge of the application, with `tryParse` where the input can be wrong. Inside, pass the value
  object on, and do not check or parse it again.
- Look for a type here before you write a new one. For something of the business itself, such as an order number, write an own
  record that checks itself in its constructor.
- Money of two currencies cannot be added: that throws `ValueObjectException`. Convert it first, with a rate from the business. Never
  use `double` for amounts, and split with `allocate`, not with `divide`.
- `DomainName` needs at least two labels, so `localhost` is none, and `münchen.de` becomes `xn--mnchen-3ya.de`. Use `unicode()` to show it.
- Enums such as `Country` have `UNKNOWN`. Check `isUnknown()` before you save one.
- Do not log a whole `CardNumber`, `JwtToken` or `TaxId` from the input text. `CardNumber` is masked when it is printed, the text is not.

## Find values in text

```java
ValueObject.detect("Mail jane@example.com, call +63 917 555 0142"); // {EMAIL=1, PHONE_NUMBER=1}
ValueObject.scan(text);                                           // each with its place and the regex that found it
ValueObject.Validate.MONEY.is.USD.test("149.99 USD");             // true

BillingDocument document = BillingDocument.parse(text);           // a Receipt, an Invoice or a Bill
document.total();
document.sources();                                               // where each field was read
```

What is read from a document is a guess. Show the sources, and let a person confirm amounts before they are booked.

## With other libraries

Each needs its library in the project: `jackson3.ValueObjectModule` for Jackson 3 and `jackson.ValueObjectModule` for Jackson 2,
`jpa.Converters` for Jakarta Persistence (they apply by themselves), and `@ValidEmail`, `@ValidIban` or
`@ValidValue(ValueObject.Type.COUNTRY)` for Jakarta Validation. `Pdf` needs PDFBox, and `Ocr` needs Tesseract.
