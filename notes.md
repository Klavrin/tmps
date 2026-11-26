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

## Flyweight

Fit more objects into the available amount of RAM by sharing state.

Pros:

- Save lots of RAM

Cons:

- You might be trading RAM for CPU cycles
- The code becomes much more complicated

## Proxy

Provide a placeholder for another object.

Pros:

- The proxy works even if the service object is not available
- Open/Closed principle. Introduce more proxies without changing the service or clients.

Cons:

- The code may become more complicated
- The response from the service might get delayed
