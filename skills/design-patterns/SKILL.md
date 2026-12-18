---
name: design-patterns
description: Choose and apply design patterns and architecture in Java (25), or find out that none is needed. Use for "which pattern fits", "what is a good architecture for this", "how should I structure this", when refactoring growing if/switch chains, class hierarchies or tight coupling, and when reviewing whether a pattern is worth it.
---

# Design patterns in Java

Start with the problem, not with the pattern. The best answer is often a method, a record or a lambda.

## How to choose

1. Say in one sentence what hurts: what changes often, what is repeated, what cannot be tested, who knows too much.
2. Look at how the project already solves it. One more way of doing the same is worse than a pattern that is not perfect.
3. Find the row below. Read the last column first, because modern Java needs fewer classes for it.
4. Compare with doing nothing. A pattern pays off with the second or third real case, not with one that might come.
5. Recommend one, and say what it costs: more classes, one more step to follow when reading, less type safety.
6. Once it is decided, ask whether it should become a convention of the codebase.

## Which one

**Making objects**

| Problem | Pattern | In today's Java |
|---|---|---|
| Many optional values, or steps until it is valid | Builder | A record with a compact constructor is enough for up to about four values. Write a builder above that, and check in `build()` |
| The caller should not know which class it gets | Factory Method | A static method `of(...)` with a `switch`. A subclass for each factory is rarely needed |
| Families that have to fit together, such as one for each provider | Abstract Factory | An interface with one method for each part. In Spring, a configuration for each profile |
| Making one is expensive, or only a little differs | Prototype | Records cannot change, so share them, with `withX(...)` methods. Never use `Cloneable` |
| There must be exactly one | Singleton | Let the dependency injection make one. Without it, an `enum` or a `static final` field. Never one with state that changes |

**Putting objects together**

| Problem | Pattern | In today's Java |
|---|---|---|
| An existing class has the wrong interface | Adapter | A small class, or a lambda if it is one method. Keep foreign types out of your domain with it |
| Add behavior without changing the class, in any combination | Decorator | A class with the same interface around it. For functions, `andThen`. Watch the order |
| Control access: later, remote, cached, allowed | Proxy | Spring does it with `@Transactional` and `@Cacheable`. Calls within the same class do not go through it |
| A subsystem has too many parts for its users | Facade | One class with the few methods that are really used. The rest package-private |
| One thing and a group of them are treated the same | Composite | A sealed interface with a record for the leaf and one for the group |
| Two things vary independently | Bridge | Pass one into the other as an interface, instead of a class for each combination |
| Very many equal objects fill the memory | Flyweight | Measure first. Share immutable values from a map |

**Working together**

| Problem | Pattern | In today's Java |
|---|---|---|
| A way of doing it is exchangeable | Strategy | A functional interface and lambdas. A `Map<Type, Strategy>` instead of a long `switch` |
| Behavior depends on a state | State | A sealed interface with a record for each state, and `switch`. For simple steps, an enum with the allowed next ones |
| The same steps, with some that differ | Template Method | Pass the differing steps as functions. Inheritance only if the framework wants it |
| Others have to know that something happened | Observer | Events of the framework, or a list of `Consumer`. Decide: in the same transaction or after it, and what happens if one fails |
| Several could handle it, one after the other | Chain of Responsibility | A list of handlers and a loop. Filters and interceptors are this |
| Keep an action, to queue, repeat or undo it | Command | A record with the data, and a handler for it |
| Many objects all know each other | Mediator | One that coordinates. Take care that it does not end up knowing everything |
| Go back to an earlier state | Memento | Immutable values: keep the old one |
| New operations on a fixed set of types | Visitor | A sealed interface and a `switch` with record patterns. The compiler finds the missing case |
| Walk through something without knowing how it is built | Iterator | Implement `Iterable`, or return a `Stream` |
| A small language with rules | Interpreter | An existing one, such as CEL or SpEL, first. Otherwise sealed records for the syntax tree |

```java
// State and Visitor without a class for each operation: a new state does not compile until every switch knows it.
sealed interface Order {
    record Draft(List<Line> lines) implements Order {}
    record Sent(List<Line> lines, Instant at) implements Order {}
    record Cancelled(String reason) implements Order {}
}

String describe(Order order) {
    return switch (order) {
        case Order.Draft(var lines) -> "Draft with " + lines.size() + " lines";
        case Order.Sent(_, var at) -> "Sent at " + at;
        case Order.Cancelled(var reason) -> "Cancelled: " + reason;
    };
}
```

## Architecture

| Situation | Start with |
|---|---|
| Small, mostly storing and showing data | Layers: web, service, storage. Nothing more |
| Rules of the business are the hard part | Domain model in the middle without a framework, with ports and adapters around it |
| Several areas with their own words | Modules for each area (modular monolith), with only their interfaces visible to each other |
| Parts are deployed or scaled separately, by separate teams | Services. Not before both are true, because calls fail, and transactions end at the border |
| Reading and writing have very different needs | Separate models for them (CQRS) in that one area only |
| Every change has to be explained later | Keep the events (event sourcing) in that one area only |

Ask before you recommend: how many people work on it, how much load there really is, what changes most often, what must never fail, and
what the team already knows. Recommend the simplest that meets the answers, and say what would have to happen before the next bigger one
is worth it.

Principles to argue with, and where each one ends, are in [references/principles.md](references/principles.md).

## Signs of the wrong pattern

- An interface with one implementation, and no second one in sight. Tests alone are no reason.
- Names such as `AbstractOrderStrategyFactory`, which tell the pattern but not what it does.
- You need the debugger to find out which class is called.
- A new case touches more files than before.

Then remove it. Going back to simple code is a refactoring like any other.
