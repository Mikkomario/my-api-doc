# MyApiDoc
MyApiDoc is a tool for documenting and testing APIs. 
It consists of two components:
1. A [command line console](data/doc/my-api-doc-console-doc.md) for updating the documentation and running tests
2. An [API](data/doc/api/api-doc.md) for serving the documentation

Table of contents:
- [Available documentation](#available-documentation)
- [Setting up MyApiDoc](#setting-up-myapidoc)
- [Writing API documentation](#writing-api-documentation)
- [Accessing the API documentation](#accessing-the-api-documentation)
- [Testing your API](#testing-your-api)

## Available documentation
Besides this README, the following documents are available for you to study:
- [Console documentation](data/doc/my-api-doc-console-doc.md)
- [Documentation API's documentation](data/doc/api/api-doc.md)
- [API documentation templates](data/doc/input-templates/api-nodes-input-template.md) and 
  [examples](data/doc/input-templates/api-nodes-example.md)
- [Custom model type templates](data/doc/input-templates/model-types-template.md) and 
  [examples](data/doc/input-templates/model-types-example.md)
- [Testing instructions](data/doc/testing-instructions.md)

## Setting up MyApiDoc
This section contains instructions on how to set up MyApiDoc console and API.

### What you need
You need a machine with JDK 21 or later for running this application. MariaDB is also required.
You'll also need Tomcat (v9 or later) for hosting the API.

If you're using a custom MariaDB user for this application (recommended), run
`grant create,alter,delete,insert,select,update on my_api_doc_db.* to '<user>'@localhost;`  
Replace `<user>` with the dedicated MariaDB user.

### Downloading the required files
Go to [Releases](https://github.com/Mikkomario/my-api-doc/releases) and download the latest version.

You can place the `console` directory in any location. Place the `webapp` directory under Tomcat's `webapps` directory.

We'll assume you know how to set up Tomcat and use it to access the web application.

### Setting up the application
Go to the `console` directory and run `java -jar my-api-doc-console.jar`. 
The application will ask you for database user and password. Provide the user you set up earlier. 
The application will also set up the database structure upon first run.

Run `api:setup` command to set up API authorization (if needed). 
Store the generated API keys in a secure location.

If you have the API documentation already prepared, run `doc:update` command to set it up.

Once the API documentation has been set up, you can use `api:restrict` command to restrict some parts of the 
documentation behind an API key.

### Authorizing the API to access the DB
There are two methods for authorizing the API to access the database:
1. If Tomcat runs under the same user as you used to run the console, 
   the DB user and password are shared between the applications.
2. If you're running Tomcat under systemctl, you can use its environment variables to set up the DB user. 
   See instructions below.

#### Setting up DB authorization via systemctl
Write the DB password (for the dedicated MariaDB user) to `/etc/credstore/db-password` (as root):
```
sudo install -d -m 0700 /etc/credstore
sudo install -o root -g root -m 0600 /dev/null /etc/credstore/db-password
sudo sh -c 'printf "%s\n" "<insert password here>" > /etc/credstore/db-password'
```
You're free to change the file name / path if you want, as long as you also update the reference in the `.service` file.

Set up other env. variables:  
Edit the `.service` file's (`/etc/systemd/system/<name of service>.service`) `[Service]` section to include:
```
DB_USER=<Dedicated MariaDB user you created>
LoadCredential=db-password:/etc/credstore/db-password
```

The web application will use these to access the database.

## Writing API documentation
Follow the [API nodes document template](data/doc/input-templates/api-nodes-input-template.md) to write the API documentation.  
You can also define custom model types using the [model types file template](data/doc/input-templates/model-types-template.md).  
Feel free to split the documentation into multiple files if you want.

Once you've written the documentation, you can use the console's `doc:update` command to 
update / store it.

## Accessing the API documentation
Use the console's doc:update command to update / store the documentation you've written.

Afterwards, the API will serve the documentation you've written. 
See [(documentation) API documentation](data/doc/api/api-doc.md) on how to use the API. 

## Testing your API
Follow [testing instructions](data/doc/testing-instructions.md) on how to write your own API tests.  
Once you've written tests, you can use the 
[console's test commands](data/doc/my-api-doc-console-doc.md#testing-commands) to run them.