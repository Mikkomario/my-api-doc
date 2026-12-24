# Model types template
Model type files are used for defining custom model types 
that are referenced from multiple API nodes or other model types.

The types may be listed across multiple files.

Each model type is listed under its own header (of level 2).

Replace all `{{ ... }}` sections with your own content.

See the [example](model-types-example.md) if needed.

## {{ Name of this model type }}
{{ Description of this model type.  
   May span multiple lines. All content until the `Properties:` line is included in the description. }}

Properties:
- {{ First model property. Follow the [property template](property-template.md) in its definition. }}
- {{ More properties, if needed. }}