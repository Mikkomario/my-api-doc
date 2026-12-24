# Property Template
Properties are used in multiple places to describe model types, response bodies, path parameters, etc. 
This file shows how to define one.

About data types:
- Basic data types are listed in the README file
- If a (JSON) array is received / generated, prefix the type with `Array:`
- If multiple data types are supported (as input) or generated (as output), separate them using `|`
- You can also reference custom model types by their name

Properties appear within lists. E.g:
- {{ Name of this property }}: {{ This property's data type. Optional. You can use a separate `Type:` property instead if you want. }}
  - Type: {{ This property's data type. Optional. Alternatively you can specify the type next to the property name. }}
  - Optional: {{ `true` if this property is optional (as input) or not always included (in output). Optional. `false` by default. }}
  - Sensitive: {{ `true` if this property contains sensitive information. Optional. `false` by default. Sensitive properties are never logged. }}
  - Description: {{ A description of this property. Optional. }}
  - Possible values:
    - {{ First possible value of an enum-like property. Optional. }}: {{ Description of this value. Optional. }}
    - {{ Second possible value. Optional. }}: {{ Description of this value. Optional. }}
  - Properties:
    - {{ Nested property of an Object type property. Optional. Follow this template in its definition. }}