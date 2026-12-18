---
name: schema-model
description: Define business models, rules, lifecycles and actions as data with the Java library schema-model (io.joshuasalcedo), and validate, store and query records with one engine. Use when code imports io.joshuasalcedo.schema, or when models or rules have to change at runtime, or to turn SQL or OpenAPI definitions into models.
---

# schema-model

Written for 1.0.0, Java 25. Check the version in the build file first, and prefer the documentation if it is newer:
https://joshuasalcedo-dev.github.io/schema-model/

```xml
<dependency>
    <groupId>io.joshuasalcedo</groupId>
    <artifactId>schema-model</artifactId>
    <version>1.0.0</version>
</dependency>
```

`schema-model-schemaorg` adds the types of schema.org, and `schema-model-generator` reads and writes SQL, OpenAPI and others. It
brings CEL, protobuf and Guava, about 9 MB, so do not add it to a small library for a few checks: a record with a check in its
constructor, or `value-object`, is enough there.

## Models and records

```java
Engine engine = Engine.builder().events(event -> log.info(event.name())).build(); // in memory

engine.models().saveLifecycle(Lifecycle.named("Order status").id("order-status")
        .state(State.of("draft", "Draft", Phase.ACTIVE).asInitial())
        .state(State.of("sent", "Sent", Phase.ACTIVE))
        .transition(Transition.of("send", "Send", "sent", "draft") // code, name, TO, FROM
                .requires("email").emits("order.sent"))
        .build());

engine.models().createModel(Model.entity("Order")
        .field(Field.text("number").identity().required().pattern("[A-Z]{2}-[0-9]+"))
        .field(Field.email("email"))
        .field(Field.decimal("price").min("0").scale(2))
        .field(Field.integer("quantity").min("1"))
        .field(Field.decimal("total").computed("double(value.quantity) * value.price").scale(2))
        .field(Field.state("status", "order-status"))
        .field(Field.text("note").requiredWhen("value.quantity > 100"))
        .build());

Record order = engine.create("order", Map.of("number", "AB-1", "price", "9.50", "quantity", 2));
engine.transition("order", order.id(), "send", Map.of("email", "a@example.com"), order.version());
engine.query(RecordQuery.of("order").where("quantity", RecordQuery.Op.GTE, 2).sortByDescending("number").page(0, 20).build());
```

## What is easily done wrong

- Rules of a model are CEL and start with `value.`, such as `value.quantity > 100`. Not `this.`, and not the bare name. In an action,
  the record is `record.` instead.
- CEL does not mix whole and decimal numbers when it calculates: write `double(value.quantity) * value.price`, and give the result
  a `scale`.
- IDs of lifecycles match `[a-z0-9-]{3,63}`: `order-status`, not `order_status`. Save the lifecycle before the model that uses it.
- The ID of a model comes from its name: `Model.entity("Order")` is `order`.
- The identity field is the ID of the record. Without one, the engine makes an ID.
- `update` and `transition` need the version that you read. If somebody else was faster, read it again and decide. Do not just
  repeat it with the new version.
- Change a state only with `transition`, never with `update`.
- A `SchemaException` has all mistakes at once in `problems()`, each with `path()` and `message()`, and `reason()` for the status, such as
  INVALID or a conflict. Show them all, and do not parse the message.
- There is a `Record` in `java.lang` too, so import `io.joshuasalcedo.schema.record.Record`.

## Actions

```java
engine.defineAction(Action.named("CloseAccount").on("customer")
        .input(Field.text("reason").required())
        .require("record.status == 'active'", "only active accounts can be closed")
        .set("status", "'closed'") // a CEL expression, so a text needs its own quotes
        .emit("customer.closed")
        .build());
engine.run("CloseAccount", "c-1", Map.of("reason", "moved away"));
```

## Storage

Implement `RecordRepository` from `port.out` for a database. `save` and `delete` must check the version, such as
`UPDATE ... WHERE version = ?`, and answer false if it does not fit. Override `query`, because the default one loads all records.
Pass it with `Engine.builder().records(...)`. The in-memory adapters are for tests.

Test each rule with a value that passes and one that does not.
