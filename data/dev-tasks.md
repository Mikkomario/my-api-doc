# Development tasks on MyApiDoc

## Bugs
API
- Token & scope retrieval doesn't work

In detailed prop JSON, we have unnecessary "content": "properties". Maybe just merge content into the parent object?
Also, all objects don't get properly completed (e.g. "pages")

Some log entries are unnecessarily long (e.g. in for loops and assignments)

Auth token type links get renewed at every doc update. 
Same with scope links.

```
Next instruction: print "asd".length
Failure: Expected end of line, got .length; print "asd".length
```

## Features
Add ask variant of prompt

Add write to file function

We need a command for checking the current auth method

Add support for messages in assert statements

Store API (doc) directories so that updates can be easier

Add support for string interpolation

## Other
When printing models, don't reorder properties