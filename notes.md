## Adapter

Allows object with incopatible interfaces to collaborate.

Pros:

- Single Responsability Principle
- Open/Closed Principle

Cons:

- Code complexity grows

## Decorator

Attach behaviors to objects by wrapping them in other objects that contain this behavior.

Pros:

- No need to create a new subclass
- Remove responsabilities from an object at runtime
- Combine several behaviors by using multiple wrappers
- Single responsability principle

Cons:

- Hard to remove wrappers
- The order matters
- The code might look ugly

## Facade

Provides a simpler interface to a library

Pros:

- Isolate code from the complexity of a subsystem

Cons:

- Can become a god object

## Bridge

Split a large class into two separate hierarchies. Can be developed separately.

Shift from inheritance to object composition

Pros:

- Open/Closed principle
- Single Responsability principle
- Create platform-independent classes and apps

Cons:

- Might make the code more complicated

## Composite

Compose objects into a tree structure and then work with these structures as if they were individual objects.

Pros:

- Easier to work with complex tree structures
- Open/Close Principle

Cons:

- Difficult to provide a common interface for classes whose functionality differs too much
