# Schemas

Ask for it: "design a schema for our orders". The agent `wiki-schema-builder` works with two sources:

1. The **glossary** of your wiki. Its terms, their definitions and other names are your words, and models and fields get their names from them.
2. The types of [schema.org](https://schema.org), as an example for what such a thing usually has.

So the glossary decides how good the result is. `wiki-definitions-builder` fills it from your pages.

You can do the same in a terminal:

```bash
wikijs schema search customer order
wikijs schema type Order price status
wikijs schema check shop.yml
wikijs schema check shop.yml --write java --package shop --to src/main/java
```

A design is YAML or JSON:

```yaml
models:
  - name: Customer
    schemaOrg: Person
    fields:
      - {name: number, type: text, identity: true, required: true}
      - {name: email, schemaOrg: email, required: true}
  - name: Order
    fields:
      - {name: number, type: text, identity: true, required: true}
      - {name: customer, type: model, model: customer, required: true}
      - {name: price, type: decimal, scale: 2}
      - {name: status, lifecycle: order-status}
    rules:
      - {expression: "value.price >= 0.0", message: The price cannot be negative}
lifecycles:
  - id: order-status
    name: Order status
    states: [{code: draft, phase: NEW}, {code: sent, phase: DONE}]
    transitions: [{code: send, from: [draft], to: sent}]
```

The check shows all problems at once, and says where your glossary has another word. Without problems, it writes Java records or SQL for
PostgreSQL. It never replaces a file. Both come from [schema-model](https://github.com/joshuasalcedo-dev/schema-model).
