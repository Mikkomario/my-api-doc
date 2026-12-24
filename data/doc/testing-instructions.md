# Testing guide
This document provides instructions on how to write and run API tests.  
You need to first document your API before you can test it.

## Test file structure
Test files are pretty simple. Each test is described in its own section under header level 2, 
where the header determines the name of the test.

After the test header, there's space for an optional description.

The test code needs to be written inside a code block. E.g:
```
print: "Hello world"
```

The test code follows a custom syntax described in this document.

## Test code syntax
The test is compiled and run one line at a time.

In the templates below, you can replace `{{ ... }}` with your own content.

### Statements
Statements start each line of code. Below is listed each statement you can run.

The `:` character after each statement is optional. E.g. you can write `print: "text"` or `print "text"`.

#### Assignment
Example: `email = "test@domain.com"`  
Template: `{{ variable name }} = {{ expression }}`

Stores the result of the specified expression into a variable. If the variable already exists, it will be overwritten.

#### Assert statement
Example: `assert: last.status == 200`  
Template: `assert: {{ condition }}`

Assert evaluates a boolean expression and fails the test if it yields `false` or `null`.

#### FAIL statement
Example: `FAIL "Maximum number of login attempts reached"`  
Template: `FAIL {{ message (optional) }}`

Causes the test to fail with the specified message.

#### Use statement
Example: use apiKey
Template: `use {{ authorization reference }}`

Causes the future API requests to use the specified authorization header value.

There are two types of authorization supported:
1. Bearer token authorization
2. Basic authorization

Bearer token is specified by simply passing the authorization token.  
E.g. `use apiKey` (which reads the variable `apiKey`) or `use "hard-coded-token"` (not recommended!).

If you want to use basic authorization instead, separate the user and password values using `+`.  
E.g. `use email + password` or use `use "root" + password`.

#### Request statement
Example: `GET examples`  
Template: `{{ request method }} {{ target node or path }}`

Executes an HTTP request to the tested API and stores the response in the `last` variable.

Supports two approaches to defining the targeted API node:
1. Using the documented node name
2. Using a custom path (must start with `/`)

When targeting a node name, case differences and any non-letter characters are ignored. 
For example, you could target a "User accounts" API node using `GET user-accounts`.

Any path parameters, query parameters and/or request body will be constructed using the currently defined variables. 
For example, if the node accepts a path parameter `userId`, 
the currently defined `userId` variable's value will be used.

If you don't want the request body to be constructed using test variables, you can specify a non-null `body` variable. 
The `body` variable will override any test variables and request body construction.

#### Print statement
Example: `print: "Current count: " + count`
Template: `print: {{ message }}`

Evaluates the expression following the `print` statement and prints the result to the console and to test logs.

#### If statement
Example:
```
if last.status == 200
  // Case: Success
  successes = successes + 1
else
  // Case: Failure
  failures = failures + 1
```

Template:
```
if {{ condition (eval) }}
  {{ code }}
  {{ more code (optional) }}
else
  {{ code (else block is optional) }}
  {{ more code (optional) }}
```

An `if` statement evaluates the condition that follows it. If the condition yields `true`, 
the indented code following the `if` statement is executed. 
Otherwise, the indented code following the `else` statement, if present, is executed instead. 
The else statement is optional.

#### While loop
Example:
```
while loops < 5
  run: attemptConnection
  loops = loops + 1
```

Template:
```
while {{ condition (eval) }}
  {{ code }}
  {{ more code (optional) }}
```

A while loop repeatedly executes the indented code following it as long as the condition that follows it yields `true`.  
Notice: If the loop repeats 1000 times, the test will automatically fail.

#### For loop
Example:
```
for result in results
  print: result
  total = total + result.value
```

Template:
```
for {{ variable (optional) }} in {{ iterable }}
  {{ code }}
  {{ more code (optional) }}
```

A for loop iterates over each item in the collection that follows it.  
The variable that precedes the `in` keyword is assigned the value of each item in the collection in turn.  
The indented code following the for loop is executed for each item in the iterable.

You can also use for without a named variable, by just passing the collection. 
In these cases, the indented code can reference the collection item using `_`. 

For example, you could write:
```
for results
  total = total + _.value
```

#### Wait statement
Example: `wait "2.5s"`
Template: `wait {{ an expression that evaluates into duration }}`

Causes the test to pause for the specified duration.  
The wait duration may be specified using a custom expression, or a hard coded value.
Value conversion logic follows that specified in Utopia Flow.
Most of the time you want to specify the wait duration using a sting by combining amount and unit.
E.g. "10seconds" or "1min".

#### Run statement
Example: `run: testApiConnection`  
Template: `run: {{ test name }}`

Causes another test to be run inside the current test.  
The test name is case-insensitive and all non-letter characters are ignored.  
E.g. You can call a test named "Test user-registration" using `run: testUserRegistration`.

#### Persist statement
Example: `persist sessionToken`  
Template: `persist {{ variable or an array of variables }}`

Persist marks a variable as persistent, meaning that the variable will keep its value across test runs / use sessions.

You can persist multiple variables at once by passing an array of variable names.  
For example, you could write: `persist [sessionToken, userId]`.

#### Prefer statement
Example: `prefer "me"`  
Template: `prefer {{ expression that yields a path element (string) }}`

The prefer statement may be used to choose between alternative request paths. 
If the preferred element appears on a request path, that path will be selected instead of potential alternative paths.

For example, if a user node could be accessed via both `/users/{userId}` and `/users/me`, 
executing `prefer "me"` would cause the future requests to always target the `/users/me` path, 
even in cases where `userId` was available.

#### Comment line
Example: `// Tests user registration next`  
Template: `// {{ Your comment }}`

Comments may be used to clarify the code. They are also printed to test logs.

### Expressions
Expressions resolve into values that are used in statements. 

Below are listed the supported expressions.

#### Hard-coded values
Example: `"text"`, `1` or `true`

The simples type of expression is a hard-coded value.  
The supported values are:
- `null`
- `true`
- `false`
- Integer literals
- Double literals
- String literals

#### Variable references
Example: `userId`

Reads the current value of a variable. Variable values are specified using [assignments](#assignment). 
If the variable hasn't been defined, yields `null`.

#### Comparison
Example: `userId == 2`

Compares the value of two expressions.  
The following comparisons are supported:
- `==`: Equality, yields `true` if the values convert to equal (e.g. `1 == "1"` yields `true`)
- `!=`: Inequality, reverse of `==`
- `<`: Less than, yields `true` if the left value is less than the right value
- `>`: Greater than, yields `true` if the left value is greater than the right value
- `<=`: Less than or equal, yields `true` if the left value is less than or equal to the right value
- `>=`: Greater than or equal, yields `true` if the left value is greater than or equal to the right value

When using `<`, `>`, `<=` or `>=`, the values are converted to double numbers before comparing them. 
If the values cannot be converted to numbers, the comparison yields `null` instead.

#### Logical operators
Example: `userId == 2 && count < 2`

Performs a logical operation on two expressions.  
The following logical operators are supported:
- `&&`: Logical AND, yields `true` if both expressions yield `true`
- `||`: Logical OR, yields `true` if at least one expression yields `true`

Empty values and values that don't convert to booleans can cause this expression to yield `null`.

#### Inverse
Example: `!success` or `-count`

Inverts the value of another expression. The exact effect depends on the data type of the processed value.

#### Combinations
Example: `"Count: " + count` or `total - 2`

Combines two or more expressions into a single expression. 
The exact effect depends on the data type of the processed value. The most common use-cases include 
string concatenation, arithmetic operations and array concatenation.

#### Arrays
Example: `[1, userId, userId == 2]`

Contains any number of expressions and returns their value as an array.

#### Current timestamp
Example: `now`

Returns the current timestamp when this expression is evaluated.

TODO: Continue