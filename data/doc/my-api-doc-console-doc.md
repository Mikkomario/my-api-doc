# MyApiDoc console
MyApiDoc provides a command line console for updating API documentation and running tests.

The console provides a specific set of commands, which are documented here.

## Console commands
The console's commands come in three categories:
1. [Commands for updating the documentation](#documentation-commands)
2. [Commands for configuring the documentation API](#documentation-api-setup-commands)
3. [Commands for running tests](#testing-commands)

The following sections describe the available commands.

### Documentation commands
The following commands allow you to [update](#update-documentation) (and [export](#export-documentation-as-json)) 
API documentation.

#### Update documentation
Syntax: `doc:update {{ api name }} {{ from directory }}`

Parameters:
1. API name: Full name of the API to update documentation for. Optional.
2. Directory: Path to the directory from which documentation files are read. Optional.

Asks you to select the specific documentation files to read 
and updates the specified API's documentation to match those files.  
The documentation files must follow the MyApiDoc documentation file format described in the 
[API nodes file template](input-templates/api-nodes-input-template.md) and 
[model types file template](input-templates/model-types-template.md).

The updated documentation will automatically be available in the documentation API and for testing.

#### Export documentation as JSON
Syntax: `doc:write {{ api name }}`

Parameters:
1. API name: Full or partial name of the API to export documentation for. Optional.

Exports the specified API's documentation as JSON / NDJSON files.

Note: The documentation is most of the time better accessed via the documentation API.

### Documentation API setup commands
The following commands may be used for setting up the documentation API. 
These should be called after you've documented the api using `doc:update`.

Available API-related commands:
- [default:set](#set-default-api)
- [restrict](#restrict-api-access)
- [setup](#setup-api-authorization)

#### Setup API authorization
Syntax: `api:setup`

Generates three authorization tokens for the API, 
which enables you to restrict parts of the documentation behind an API key.

The generated keys are:
1. Developer key: Used for generating more keys and for controlling the API as a whole
2. Admin key: May be used to access restricted API documentation
3. Public key: May be used to access lightly restricted API documentation

The developer key may be used in a `POST /tokens/{{ token type }}` request to generate more keys.  
The available token type values are:
1. `developer`
2. `admin`
3. `admin.swap`, which generates a temporary one-time key that may be swapped for an admin token using 
   a `POST /tokens` request.
4. `public`

#### Restrict API access
Syntax: `api:restrict {{ api name }}`

Parameters:
1. API name: Full or partial name of the API to restrict access to. Optional.

Restricts certain parts of the documentation behind an API key / authorization scope. 
Access is determined by the token type used by the documented API nodes. 
For example, if a node is only accessible using an "admin key", according to the documentation, 
you can restrict all such nodes to require an admin (documentation) key.

#### Set default API
Syntax: `api:default:set {{ api name }}`

Parameters:
1. API name: Full or partial name of the API to set as default. Optional.

Makes the specified API the default API in the documentation API, causing `/nodes` and `/node-groups` to target that 
API's nodes by default. If you only have one API, this only has the effect of flagging that api as the default.

### Testing commands
The following commands allow you to test your documented API using your own test code. 
See [testing instructions](testing-instructions.md) on how to write your API tests.

Testing mode is activated using the [test](#enable-testing-mode) command, which then enables the other testing commands.

Commands available in testing mode:
- Inspecting tests:
  - [list](#list-tests)
  - [show](#show-test-code)
- Running tests and executing code:
  - [run](#run-test)
  - [eval](#evaluate-code)
- Inspecting the test context:
  - [print](#print-context)
  - [persisted](#list-persisted-variables)
  - [auth](#show-current-authorization)
- Manipulating the test context:
  - [reload](#reload-tests)
  - [reset](#reset-test-context)
  - [clear](#clear-context)

#### Enable testing mode
Syntax: `test {{ api name }}`

Parameters:
1. API name: Full or partial name of the API to test. Optional.

Compiles the API's test files and enables testing mode.  
If compilation fails, an error is shown, and you're given the chance to fix the issues and try again.

The first time this command is run for each API, you're asked to locate the test files 
and determine the tested API root URL (e.g. a local development server or a dedicated test server).

#### List tests
Syntax: `list` or `ls`

Lists all available tests for the current API.

#### Show test code
Syntax: `show {{ test }}`

Parameters:
1. Test name: Full or partial name of the test to show. Optional.

Prints the test's code.

#### Run test
Syntax: `run {{ test }}`

Parameters:
1. Test name: Full or partial name of the test to run. Optional.

Runs the specified test. If the test fails, gives you options on how to proceed.

#### Reload tests
Syntax: `reload`

Reads and compiles the test files again.

#### Reset test context
Syntax: `reset`

Resets the current test context, clearing all non-persisted variables, simulating the state of reopening the console.

#### Clear context
Syntax: `clear`

Clears all variables, including persisted variables.

#### Evaluate code
Syntax: `eval`

Enters evaluation mode where you can run arbitrary test code one line at a time.  
The currently active test context / state will be used. 
I.e. you will have access to all currently set variables, the result of the last executed API request, etc. 
This can be useful for debugging.

#### Print context
Syntax: `context:print`

Displays the value of all currently defined variables.  
Add the `-S` flag to include sensitive values.

#### List persisted variables
Syntax: `persisted`

Lists all variables that are persisted across console sessions.  
Add the `-V` flag to also display the current value of each persisted variable.

#### Show current authorization
Syntax: `auth`

Displays the currently used authorization token, or the currently defined basic authorization.