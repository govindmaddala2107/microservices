# Microservices

## Spring Cloud Config and H2 JPA
- Let's say now we have config files in some cloud or git, then we have to get on to one server and other clients will use them.

### Spring Cloud Server and setup:
- Create server with ```spring-cloud-config-server``` dependency.
- In ```ConfigserverApplication``` file, add **@EnableConfigServer** annotation.
- In application.yml, add like 
  ```yaml
  spring:
    application:
      name: configserver

    cloud:
      config:
        server:
          git:
            uri: https://github.com/govindmaddala2107/app-config
            
            # If git repo is private add username and password
            username: ${GIT_USER}
            password: ${GIT_TOKEN}

    logging:
      level:
        org.springframework.cloud.config.server: ERROR

    server:
      port: 888
  ```
- If git repo is private add username and password and hard code the value in yml file or pass from envi variables like below mentioned image:
  - GIT_USER and GIT_TOKEN has to be passed from ![ENVI Variables](images/enviVariables.png)
  

#### Git setup 
  - Also create some config.yml fine in git [for example] [app-config](https://github.com/govindmaddala2107/app-config) repo in git with yml files with names exactly equal app names of microservices:
    - for example ```spring.application.name=h2jpa``` file name should be 
      - default: h2jpa.yml
      - dev: h2jpa-dev.yml
      - prod: h2jpa-prod.yml

##### Accessing endpoints of :
  - [default h2Jpa yml](http://localhost:888/h2jpa/default)
    ```json
    {
      "name": "h2jpa",
      "profiles": [
        "default"
      ],
      "label": null,
      "version": "e016839489ea9dbc4b12c8a3695c484d96a263f0",
      "state": "",
      "propertySources": [
        {
          "name": "https://github.com/govindmaddala2107/app-config/h2jpa.yml",
          "source": {
            "spring.application.name": "h2jpa",
            "spring.h2.console.enabled": true,
            "spring.datasource.url": "jdbc:h2:mem:testdb",
            "build.id": 102,
            "build.version": "v3",
            "build.date": 31102026,
            "server.servlet.context-path": "/api/public"
          }
        }
      ]
    }
    ```
    - [dev h2Jpa yml](http://localhost:888/h2jpa/dev)
      ```json
      {
        "name": "h2jpa",
        "profiles": [
          "dev"
        ],
        "label": null,
        "version": "6f2fe9d5040970e096abdd97e6b2ec985a861d12",
        "state": "",
        "propertySources": [
          {
            "name": "https://github.com/govindmaddala2107/app-config/h2jpa-dev.yml",
            "source": {
              "spring.application.name": "h2jpa",
              "spring.h2.console.enabled": true,
              "spring.datasource.url": "jdbc:h2:mem:dev",
              "build.id": 101,
              "build.version": "dev1",
              "build.date": 31102026,
              "server.servlet.context-path": "/api/public"
            }
          },
          {
            "name": "https://github.com/govindmaddala2107/app-config/h2jpa.yml",
            "source": {
              "spring.application.name": "h2jpa",
              "spring.h2.console.enabled": true,
              "spring.datasource.url": "jdbc:h2:mem:testdb",
              "build.id": 102,
              "build.version": "v3",
              "build.date": 31102026,
              "server.servlet.context-path": "/api/public"
            }
          }
        ]
      }
      ```


### Spring Cloud Client and setup:
- Now here we want to access details from server.
- Dependencies needed are:
  - spring-cloud-starter-config [for client setup]
  - spring-boot-starter-actuator [for refresh the server without downtime and to fetch latest changes in config]
- Code Setup:
  - Before:
    ```yaml
    spring:
      application:
        name: h2jpa
      config:
        import: configserver:http://localhost:888
      h2:
        console:
          enabled: true
      datasource:
        url: jdbc:h2:mem:testdb
    ```
  - After Config Client setup:
    ```yaml
    spring:
      application:
        name: h2jpa
      config:
        import: configserver:http://localhost:888
    server:
      servlet:
        context-path: /api/public

    # It is to enable refresh server with actuator
    management:
        endpoints:
          web:
            exposure:
              include: refresh
    ```
- Now let's say config values changed in git, now using acuator, we can hit refresh api to restart the server and can hit the api to get updated values:
  - To create this scenario, I have created an api to fetch build details. 
  - In git, in h2jpa.yml I kept:
    ```yaml
    build:
    id: 102
    version: v3
    date: 31102026
    ```
    - [Build Info](http://localhost:8080/api/public/build-info) returns
      ```json
      {
        "id": 102,
        "version": "v3",
        "date": 31102026
      }
      ```
  - Now I have updated values in git, in h2jpa.yml like 
    ```yaml
    build:
    id: 103
    version: updated4
    date: 31102026
    ```
  - Now on hitting [Build Info](http://localhost:8080/api/public/build-info) returns same 
    ```json
    {
      "id": 102,
      "version": "v3",
      "date": 31102026
    }
    ```
  - To get updated values, we have to restart h2jpa app in general, but with spring actuator refresh, it is very easy:
    - hit POST call [Actuator Refresh](http://localhost:8080/api/public/actuator/refresh) with request body and we will get changes in response like below:
      ```json
      [
        "config.client.version",
        "build.version",
        "build.id",
        "build.date"
      ]
      ```
  - Now on hitting building-info, i will get updated data:
    ```json
    {
      "id": 103,
      "version": "updated4",
      "date": 31102026
    }
    ```

### Storing Configurations in Database for Dynamic Updates:
  - Here we can store configuration settings in database and can use.
  - Dependencies needed are:
    - ```JDBC API ```
      - Database Connectivity API that defines how a client may connect and query a database.
    - ```PostgreSQL Driver [Any SQL Database]```
      - A JDBC and R2DBC driver that allows Java programs to connect to a PostgreSQL database using standard, database independent Java code.
  - Config Server application.yml settings are as follow:
    ```yaml
    spring:
      application:
        name: configserver
      profiles:
        active: jdbc
      datasource:
        url: jdbc:postgresql://localhost:5432/configdb
        username: postgres
        password: postgres
        driver-class-name: org.postgresql.Driver
      cloud:
        config:
          server:
            jdbc:
              sql: >
                SELECT PROP_KEY, PROP_VALUE
                FROM PROPERTIES
                WHERE APPLICATION=? AND PROFILE=? AND LABEL=?
              default-label: main
    ```
  - spring.profiles.active should be **jdbc** when we use database for configuration, else springboot will consider git.

### File-Based Configuration:
- Also we can keep file based configuration and it is called as **native** configuration.
- #### Cloud Server Setup:
  - create **config** folder in ```configserver > src > main > resources > config``` and create files for project **h2jpa** like:
    - h2jpa.yml [keep content of h2jpa.yml file present in git]
    - h2jpa-dev.yml [keep content of h2jpa-dev.yml file present in git]
      - i.e file name should be alike application name.
  - Now in **application.yml** keep config like:
    ```yaml
    spring:
      application:
        name: configserver
      profiles:
        active: native # to tell to use local file system
      cloud:
        config:
          server:
            native:
              search-locations: classpath:/config # to check config folder in resources
    logging:
      level:
        org.springframework.cloud.config.server: ERROR

    server:
      port: 888
    ```
- #### Cloud Client Setup:
  - Now in client, delete all *.yml files and keep **application.yml** and keep
    ```yaml
    spring:
      application:
        name: h2jpa
      config:
        import: configserver:http://localhost:888
      profiles:
        active: dev
    ```
  - [Build-Info-With-Files](http://localhost:8080/api/public/build-info) returns like 
    - In General, it returns content from h2jpa.yml
      ```json
      {
        "id": 101,
        "version": "NativeDefault",
        "date": 31102026
      }
      ```
    - for spring.profiles.active = "dev", returns content from h2jpa-dev.yml
      ```json
      {
        "id": 101,
        "version": "NativeDev",
        "date": 31102026
      }
      ```
    
  

- #### Dynamic updation of Config using RabbitMQ:
  - ##### RabbitMQ setup: 
    - ###### Setup in Machine
      - RabbitMQ can be installed locally but using docker we can install it by 
        ```powershell
        # latest RabbitMQ 4.x
        docker run -d --name rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:4-management
        ```
      - rabbitmq runs on port 5674 and rabbitmq-management runs on 15672.
      - default credentials are guest and guest.
    - ###### Setup in Springboot project:
      - Dependency need is 
        ```xml
        <dependency>
          <groupId>org.springframework.cloud</groupId>
          <artifactId>spring-cloud-starter-bus-amqp</artifactId>
        </dependency>
        ```
      - setup in application.yml is
        ```yaml
        spring
            rabbitmq:
              host: localhost
              port: 5672
              username: guest
              password: guest

        management:
          endpoints:
            web:
              exposure:
                include: "*" # to include /busrefresh 
        ```
        - this could subscribe our springboot project to rabbitmq.
        - Detailed RabbitMQ is available [here](#local-setup-and-springboot-setup)
    

  - ##### Other required configuration for Dynamic updation:
    - ##### Config Server setup: 
      - **Dependencies needed:** 
        - Actuator
        - Spring Boot Starter AMQP
        ```xml
        <dependency>
          <groupId>org.springframework.boot</groupId>
          <artifactId>spring-boot-starter-actuator</artifactId>
        </dependency>
        <dependency>
          <groupId>org.springframework.cloud</groupId>
          <artifactId>spring-cloud-starter-bus-amqp</artifactId>
        </dependency>
        ```
        - Same dependencies are needed for **Config Client** also.
      - **Config setup:**
        - Before setup is 
          ```yaml
          spring:
            application:
              name: configserver
            profiles:
              active: native
            cloud:
              config:
                server:
                  native:
                    search-locations: file:///C:\Users\EDIUS X\Desktop\gomad\microservices\microservices_config\configserver\src\main\resources\config
          #          search-locations: classpath:/config
            rabbitmq:
              host: localhost
              port: 5672
              username: guest
              password: guest

          management:
            endpoints:
              web:
                exposure:
                  include: "*"
          server:
            port: 8888
          ```
        - for dynamic updation classpath should not be used because on application startup, it will bundle the config files when we configure with classpath.
        - So for this, configuration will be like: **file:** followed by **///** and **full path of config** folder.
      
    - ##### COnfig Client Setup:
      - **Dependencies needed:**
        - actuator and Spring Boot Starter AMQP
      - **Config setup:**
        - Almost no changes but only we add actuator endpoints inclusion and rabbitmq subscription
        ```yaml
        spring:
          application:
            name: orders
          config:
            import: optional:configserver:http://localhost:8888
          rabbitmq:
            host: localhost
            port: 5672
            username: guest
            password: guest

        management:
          endpoints:
            web:
              exposure:
                include: "*"

        server:
          port: 8082
        ```
    - ###### API Endpoints using:
      - [Orders Config details-Dev](http://localhost:8888/orders/dev)
        ```json
        {
          "name": "orders",
          "profiles": [
            "dev"
          ],
          "label": null,
          "version": null,
          "state": null,
          "propertySources": [
            {
              "name": "file:/C:/Users/EDIUS X/Desktop/gomad/microservices/microservices_config/configserver/src/main/resources/config/orders-dev.yml",
              "source": {
                "build.id": 101,
                "build.version": "NativeDev",
                "build.date": 1086486
              }
            },
            {
              "name": "file:/C:/Users/EDIUS X/Desktop/gomad/microservices/microservices_config/configserver/src/main/resources/config/orders.yml",
              "source": {
                "build.id": 101,
                "build.version": "NativeDefault",
                "build.date": 1086486
              }
            }
          ]
        }
        ```
      - [Orders Built Info](http://localhost:8082/build-info)   
        - Active profile is default
        ```json
        {
          "id": 101,
          "version": "NativeDefault",
          "date": 1086486,
          "service": "orders"
        }
        ```
      - Let's say version is changed from "NativeDefault" to "NativeDefaultUpdated"
        - Automatically in config server, it will update, no need of refresh but to get updated one in Clients, you need to run **/busrefresh** on either client or server [anything works fine].
      - Now make sure docker is running and run POST method [BusRefresh](http://localhost:8888/actuator/busrefresh) and [Orders Built Info](http://localhost:8082/build-info) will return 
        ```json
        {
          "id": 101,
          "version": "NativeDefaultUpdated",
          "date": 1086486,
          "service": "orders"
        }
        ```

### Spring Cloud Config Encryption (`encrypt.key`)

##### Why do we need `encrypt.key`?

In real-world applications, configuration files often contain sensitive information such as:

- Database passwords
- API keys
- OAuth client secrets
- SMTP passwords
- Third-party service credentials

Storing these values in plain text inside Git repositories is a security risk.

Spring Cloud Config Server provides encryption support so that sensitive values can be stored in encrypted form inside the Config Repository.

---

##### Configuration

```yaml
encrypt:
  key: my-secret-encryption-key
```

Example:

```yaml
encrypt:
  key: Govind@2026#SecretKey
```

The Config Server uses this key to:

- Encrypt plain text values
- Decrypt encrypted values before sending them to clients

---

##### How It Works

###### Step 1: Encrypt a Secret

Request:

```http
POST /encrypt
Content-Type: text/plain

mypassword
```

Response:

```text
AQBXCDFGH123456...
```

---

###### Step 2: Store in Config Repository

Instead of:

```yaml
spring:
  datasource:
    password: mypassword
```

Store:

```yaml
spring:
  datasource:
    password: "{cipher}AQBXCDFGH123456..."
```

Commit the file to Git.

---

###### Step 3: Client Fetches Configuration

Client Application:

```yaml
spring:
  config:
    import: configserver:http://localhost:8888
```

When the client requests configuration:

```text
http://localhost:8888/myapp/default
```

Config Server automatically decrypts:

```yaml
password: "{cipher}AQBXCDFGH123456..."
```

and returns:

```yaml
password: mypassword
```

The client never needs to perform decryption.

---

###### Real-Time Example

###### Config Repository

```yaml
spring:
  datasource:
    username: postgres
    password: "{cipher}AQBXCDFGH123456..."
```

###### Config Server

```yaml
encrypt:
  key: Govind@2026#SecretKey
```

###### Client Application

```yaml
spring:
  config:
    import: configserver:http://localhost:8888
```

Result:

```java
@Value("${spring.datasource.password}")
private String password;
```

Value received:

```text
mypassword
```

even though Git contains only the encrypted value.

---

###### Security Benefits

✅ Passwords are not stored in plain text

✅ Developers cannot easily view production secrets

✅ Safe to keep encrypted values in Git

✅ Centralized secret management

✅ Applications receive decrypted values transparently

---

###### Best Practice

- ###### Avoid Hardcoding
  - Instead of:
  ```yaml
  encrypt:
    key: my-secret-key
  ```

Use:

```yaml
encrypt:
  key: ${ENCRYPT_KEY}
```

Windows:

```cmd
set ENCRYPT_KEY=MySuperSecretKey
```

Linux:

```bash
export ENCRYPT_KEY=MySuperSecretKey
```

---



##### Changing the Key

If you change:

```yaml
encrypt:
  key: old-key
```

to

```yaml
encrypt:
  key: new-key
```

all previously encrypted values become invalid and must be encrypted again.

---

##### Use Strong Keys

Bad:

```yaml
encrypt:
  key: password
```

Good:

```yaml
encrypt:
  key: G0v!nd@2026#ConfigServer$Secret
```

---

##### Typical Production Usage

```text
Git Repository
     │
Encrypted Secrets
     │
     ▼
Spring Cloud Config Server
(encrypt.key)
     │
Decrypts Values
     │
     ▼
Microservices
Receive Plain Text Configuration
```

---

###### Summary

`encrypt.key` is used by Spring Cloud Config Server to encrypt and decrypt sensitive configuration values such as database passwords, API keys, and secrets. It allows secure storage of configuration in Git while transparently providing decrypted values to client applications at runtime.

###### Cloud Server exposes 2 endpoints:
- Encrypt:
  - [Encrypt Text](http://localhost:888/encrypt) accepts text content and returns encrypted content:
  ![EncryptExample](images/EncryptExample.png)
- Decrypt:
  - [Decrypt Text](http://localhost:888/decrypt) accepts encrypted content and returns decrypted content:
  ![DecryptExample](images/DecryptExample.png)
- For encryption and decryption, encrypt.key will be used.

##### Keystore & RSA Key Pair:
- Instead of storing a plain-text encryption key directly in application.yml, Spring Cloud Config can use a Java Keystore.

- A Keystore is a secure file that stores encryption keys and certificates.

- Using the Java keytool utility, an RSA key pair (public key and private key) can be generated and stored inside the keystore.

- Spring Cloud Config Server uses the key pair from the keystore to:
  - Encrypt sensitive data (e.g., database passwords)
  - Decrypt encrypted values before sending configuration to clients

- ##### Benefits:
  - More secure than storing encryption keys in plain text
  - Easier key management
  - Suitable for production environments
  - Supports asymmetric encryption using RSA key pairs
- ##### How Encryption and Decryption Work with a Keystore

  - ###### Encryption

    - When a sensitive property (e.g., a database password) needs to be secured, Spring Cloud Config Server uses the **public key** from the RSA key pair stored in the keystore to encrypt the value.

      ```text
      Plain Text Password
              ↓
      Public Key
              ↓
      Encrypted Value ({cipher}...)
      ```

    - The encrypted value can then be safely stored in the Git configuration repository.

  - ###### Decryption

    - When a client application requests configuration from the Config Server, the server uses the **private key** from the keystore to decrypt the encrypted property before returning it.
      ```text
      Encrypted Value ({cipher}...)
                ↓
            Private Key
                ↓
          Plain Text Value
      ```

    - The client receives the actual value and does not need to perform any decryption.
  - ###### Why Use a Key Pair?
    - Public key is used for encryption.
    - Private key is used for decryption.
    - Private key remains securely stored in the Config Server.
    - Sensitive values can be safely stored in Git repositories.
    - More secure than storing a plain text encryption key.

  - ###### Flow
    ```text
    Client Secret
        ↓
    Encrypt (Public Key)
        ↓
    Store in Git Repository
        ↓
    Config Server Reads Value
        ↓
    Decrypt (Private Key)
        ↓
    Send Plain Text to Client Application
    ```
- ##### How RSA is different from AES ?
  - AES is like having **one master key** for a safe, while **RSA** is like having a **lock and key pair** where
    - one key is public [which can be exposed/shared to public] (to lock i.e encryption) and
    - another key is private [we will keep it with us secretly] (to unlock i.e decryption) and
- ##### What is Keytool and why use it ?
  - Keytool is a command-line utility provided with JDK.
  - It helps you create and manage:
    - keystores
    - generate key pairs (eg: RSA Keys) and
    - handle digital certificates.
- ##### Command to create Keystore is:
  - Check ```where java``` and we get
    ```powershell
    C:\Users\mveerano>where java
    C:\Program Files\Eclipse Adoptium\jdk-18.0.2.101-hotspot\bin\java.exe
    C:\Program Files\Eclipse Adoptium\jdk-21.0.8.9-hotspot\bin\java.exe
    ```
  - Go to bin and we find **keytool.exe** and open cmd over there and run below command
    ```powershell
    keytool -genkeypair -alias config-server-key -keyalg RSA -dname "CN=Config Server,OU=Spring Cloud,O=Company" -keypass govirosh -keystore C://certi/certiconfig-server.jks -storepass govirosh
    ```
  - In Short
    ```text
    -keystore  = Password for the .jks file
    -storepass = Unlocks the keystore
    -alias     = Name of the key inside the keystore
    -keypass   = Password for the private key
    -keyalg    = RSA algorithm
    -dname     = Certificate owner details
    ```
    - Think of it like:
      ```text
      Locker (Keystore File)
        Password → storepass
      ------------------------------------------------------
      Inside Locker:
        Key Named → alias
        Protected By → keypass
      ```

  - Detailed Explanation of each param: 
    - **-genkeypair**:
      - Generates a new public/private key pair.
      - Public Key  → Used for Encryption
      - Private Key → Used for Decryption
      - Spring Cloud Config uses this key pair to encrypt and decrypt secrets.
    - **-alias config-server-key**
      - A unique name that identifies the key entry inside the keystore like below
        ```text
        Keystore (config-server.jks)
          └── config-server-key
        ```
      - And Spring Boot configuration:
        ```yaml
        encrypt:
          key-store:
            alias: config-server-key
        ```
    - **-keyalg RSA**
      - Specifies the encryption algorithm.
      - RSA = Asymmetric Encryption [For Spring Cloud Config, RSA is typically used.]
      - Common alternatives:
        - DSA
        - EC
    - **-dname**
      - Distinguished Name (certificate owner information).      
        | Part | Meaning |
        | :--- | :--- |
        | CN | Common Name |
        | OU | Organizational Unit |
        | O | Organization |
        | L | Locality/City |
        | ST | State |
        | C | Country |
      - Our own command can be like ```-dname "CN=Config Server,OU=Microservices,O=GoMad,L=Bangalore,ST=Karnataka,C=IN"```
      - This information becomes part of the generated certificate.
    - **-keypass mypass**
      - Password protecting the private key.
        ```text
        Private Key Password = mypass
        ```
      - Spring Boot:
        ```yaml
        encrypt:
          key-store:
            secret: mypass
        ```
    - **-keystore config-server.jks**
      - Name of the Java Keystore file to create.
      - It creates **config-server.jks**.
      - This file contains:
        - Certificate
        - Public Key
        - Private Key
      - Place it in:
        - src/main/resources/ or
        - config/
    - **-storepass mypass**
      - Password protecting the keystore file itself.
        ```text
        Keystore Password = mypass
        ```
      - Springboot:
        ```yaml
        encrypt:
          key-store:
            password: mypass 
        ```
  - ##### Mapping to Spring Cloud Config
    - If created using:
      ```powershell
      keytool -genkeypair ^
      -alias config-server-key ^
      -keyalg RSA ^
      -keypass mypass ^
      -keystore config-server.jks ^
      -storepass mypass
      ```
    - then:
      ```yaml
      encrypt:
        key-store:
          location: classpath:config-server.jks
          password: mypass
          alias: config-server-key
          secret: mypass
      ```
    - Recommended Production Command:
      ```powershell
      keytool -genkeypair `
      -alias config-server-key `
      -keyalg RSA `
      -keysize 2048 `
      -validity 3650 `
      -dname "CN=Config Server,OU=Microservices,O=GoMad,L=Bangalore,ST=Karnataka,C=IN" `
      -keypass StrongKeyPassword123 `
      -keystore config-server.jks `
      -storepass StrongStorePassword123 
      ```
    - Additional options:
      - keysize 2048 → RSA key length (recommended minimum)
      - validity 3650 → certificate valid for 10 years
  - ###### Config setup:
    - No changes in client setup
    - In Cloud config Server side:
      - Copy C://certi/certiconfig-server.jks to src/main/resources of cloud config server folder.
    - application.yml will be like:
      ```yaml
      spring:
        application:
          name: configserver
        cloud:
          config:
            server:
              git:
                uri: https://github.com/govindmaddala2107/app-config
                #          If git repo is private add username and password
                username: ${GIT_USER}
                password: ${GIT_TOKEN}
      # encrypt:
      #   key: {ENCRYPT_KEY}

      encrypt:
        key-store:
          location: config-server.jks
          password: ${CONFIG_PASSWORD}
          alias: config-server-key
          secret: ${CONFIG_PASSWORD}
      logging:
        level:
          org.springframework.cloud.config.server: ERROR

      server:
        port: 888
      ```
  - Same Encrypt and Decrypt works same but now encrypted response will be a bigger string like:
    ```text
    AQCctP2LLrURp2WqovmUH6QdBN6jw5dKkvkent4YScF/wO73pu720TukJnOtqDYjll2tMn5yn35NL/bTEgMx/XMUzbKHt0mzxd2nr1L9mC2VvLwHTdLRz2W3bPBFxT2fycE0C+R8MHwX3oaMYd6tMOqZbNX7njHwUP0GDH9FvkCCyEihPj3yuQ3Qz3z0Q5061ODqnxfMBaJX2ETzRx0tBTzJesf9AdvqGiKlDnJjzkOLr4yCmGHk7igXfB4ehQ0Y+Xk0vmex54gUunLPUdaPENdpC+pB11HDaJyltp2FCBt1ZD7aCNaeYATv+ltGz2lWoELAQOI5VbsKml3u3K5UjJPvFW7LP9BWf8/kO/y97bE90ltbBaqOooF5b2QUhTAzuNs=
    ```
    - If you want to keep these ciphered values in db, keep them like 
      ```text
      {cipher}AQCctP2LLrURp2WqovmUH6QdBN6jw5dKkvkent4YScF/wO73pu720TukJnOtqDYjll2tMn5yn35NL/bTEgMx/XMUzbKHt0mzxd2nr1L9mC2VvLwHTdLRz2W3bPBFxT2fycE0C+R8MHwX3oaMYd6tMOqZbNX7njHwUP0GDH9FvkCCyEihPj3yuQ3Qz3z0Q5061ODqnxfMBaJX2ETzRx0tBTzJesf9AdvqGiKlDnJjzkOLr4yCmGHk7igXfB4ehQ0Y+Xk0vmex54gUunLPUdaPENdpC+pB11HDaJyltp2FCBt1ZD7aCNaeYATv+ltGz2lWoELAQOI5VbsKml3u3K5UjJPvFW7LP9BWf8/kO/y97bE90ltbBaqOooF5b2QUhTAzuNs=
      ```


## Inter-Communication between Services: [Refer inter_services]
- There are 2 ways of communication between microservices:
  - Synchronous Communication
    - One by One request will be handled and others have to wait until current one is handling.
  - Asynchronous Communication
    - Multiple requests will be handled at once.
### Synchronous Communication
- There are different ways of implementing Synchronous Communication and they are:
  - Rest Template
  - OpenFeign
  - RestClient
  - WebClient
  - HTTP Interfaces
- Evolution of Synchronous Communication:
  - Early Days: Manual HTTP Calls & Low-Level Clients
  - Introduction of Client-Side Load Balancing & Service Discovery
  - Declarative HTTP Clients: OpenFeign & Beyond
  - Other HTTP Clients
- #### The Early Days: Manual HTTP Calls and Low-Level Clients
  - **Direct HTTP Client Usage**
    - In the initial stages, services communicated using basic HTTP clients (like Apache HttpClient) or even raw socket programming
    - This required developers to manually handle request creation, response parsing, error handling, and retries.
  - **Spring's RestTemplate**
    - As microservices became more popular, Spring introduced RestTemplate
    - Simplified making HTTP calls by providing higher-level methods
    - Still required explicit configuration for aspects like timeouts, error handling, and manual integration with client-side load balancing
      ```java
      RestTemplate restTemplate = new RestTemplate();
      String response = restTemplate.getForObject("http://example.com/api/resource", String.class);
      ```
    - Introduced in Spring for simplifying REST calls.
    - Uses methods like getForObject() or postForEntity().
    - Ideal for straightforward, blocking HTTP interactions.
- #### Introduction of Client-Side Load Balancing & Service Discovery
  - **Eureka**
    - To tackle issues like service instance management and fault tolerance, things like Eureka (for service discovery) were integrated with RestTemplate
    - This made interservice communication more resilient and dynamic, allowing calls to automatically distribute among available service instances.
- #### Declarative HTTP Clients: OpenFeign and Beyond
  - **OpenFeign**
    - Recognizing the repetitive nature of REST call boilerplate, declarative clients such as **OpenFeign** emerged
    - With OpenFeign, developers can define a Java interface annotated with mapping annotations
      ```java
      @FeignClient(name = "example-service", url = "http://example.com")
      public interface ExampleFeignClient {
          @GetMapping("/api/resource")
          String getResource();
      }
      ```
- #### Other HTTP Clients [Modern (New) REST Clients]
  - **WebClient**
    - Introduced in Spring 5 WebFlux for asynchronous operations.
    - Supports reactive programming and integrates well with Mono and Flux
    - Ideal for high-throughput applications.
      ```java
      WebClient webClient = WebClient.create("http://example.com");
      Mono<String> response = webClient.get()
          .uri("/api/resource")
          .retrieve()
          .bodyToMono(String.class);
      ```
    - Our setup
      ```java
      <!-- WebClientConfig -->
      @Configuration
      public class WebClientConfig {

          @Bean
          public WebClient webClient(WebClient.Builder builder){
              return builder.baseUrl("http://localhost:8081").build();
          }
      }


      <!-- ProviderWebClient -->
      @Service
      @RequiredArgsConstructor
      public class ProviderWebClient {

          private final WebClient webClient;

          public Mono<String> getInstanceInfo() {
              return webClient.get()
                      .uri("/instance-info")
                      .retrieve()
                      .bodyToMono(String.class);
          }
      }

      <!-- WebClientController -->
      @RestController
      @RequiredArgsConstructor
      @RequestMapping("/api/web-client")
      public class WebClientController {

          private final ProviderWebClient providerWebClient;

          @GetMapping
          public Mono<String> getInstanceInfo(){
              return providerWebClient.getInstanceInfo();
          }

          @GetMapping("/basic")
          public Mono<String> getInstanceInfoBasic(){
              WebClient webClient = WebClient.create();
              return webClient.get()
                      .uri("http://localhost:8081/instance-info")
                      .retrieve()
                      .bodyToMono(String.class);
          }
      }


      <!-- -----[Provider in another repo]----- -->
      @RestController
      public class InstanceController {

          @Value("${server.port}")
          private String port;

          private final String instanceId = java.util.UUID.randomUUID().toString();

          @GetMapping("/instance-info")
          public String getInstanceInfo(){
              System.out.printf("Request received at instance running on port: %s\n", port);
              return String.format("Instance served by PORT: %s. Instance ID: %s", port, instanceId);
          }
      }
      ```
  - **RestClient**
    - Introduced in Spring 6 and is modern alternative to RestTemplate.
    - Provides a fluent API similar to WebClient but remains synchronous.
      ```java
      RestClient restClient = RestClient.create("http://example.com");
      String response = restClient.get()
          .uri("/api/resource")
          .retrieve()
          .body(String.Class);
      ```
  - **HTTP Interfaces (Spring 6)**
    - Annotated interface with a generated, dynamic proxy implementation
    - Similar to OpenFeign but built into Spring 6+ without requiring Spring Cloud.
    - Uses @HttpExchange to declare REST clients in a declarative way.
      ```java
      @HttpExchange(url = "/api/resource", method = HttpMethod.GET)
      public interface MyApiClient {
          String getResource();
      }
      ```
  
### Asynchronous Communication
  - **WebClient**
    - Introduced in Spring 5 WebFlux for asynchronous operations.
    - Supports reactive programming and integrates well with Mono and Flux
    - Ideal for high-throughput applications.
      ```java
      WebClient webClient = WebClient.create("http://example.com");
      Mono<String> response = webClient.get()
          .uri("/api/resource")
          .retrieve()
          .bodyToMono(String.class);
      ```

## Service Registry:
### Code changes:
  #### Server
  - Dependencies needed:
    - Eureka Server Spring Cloud Discovery
      ```xml
      <!-- Parameter -->
      <spring-cloud.version>2025.1.4</spring-cloud.version>

      <!-- Dependency -->
      <dependency>
        <groupId>org.springframework.cloud</groupId>
        <artifactId>spring-cloud-starter-netflix-eureka-server</artifactId>
      </dependency>


      <!-- dependencyManagement -->
      <dependencyManagement>
        <dependencies>
          <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-dependencies</artifactId>
            <version>${spring-cloud.version}</version>
            <type>pom</type>
            <scope>import</scope>
          </dependency>
        </dependencies>
      </dependencyManagement>
      ```
  - In Main class, add **@EnableEurekaServer** annotation on top of class.
  - In application.yml:
    ```yaml
    spring:
      application:
        name: eureka

    server:
      port: 8761

    eureka:
      client:
        register-with-eureka: false
        fetch-registry: false
    ```
  - [Eureka Page](http://localhost:8761/)
    ![Euraka Home Page](images/EurekaHomePage.png)
  
  #### Client
  - Dependencies needed:
    - Eureka Discovery Client Spring Cloud Discovery
      - A REST based service for locating services for the purpose of load balancing and failover of middle-tier servers.
      ```xml
      <!-- Parameter -->
      <spring-cloud.version>2025.1.4</spring-cloud.version>

      <!-- Dependency -->
      <dependency>
        <groupId>org.springframework.cloud</groupId>
        <artifactId>spring-cloud-starter-netflix-eureka-client</artifactId>
      </dependency>


      <!-- dependencyManagement -->
      <dependencyManagement>
        <dependencies>
          <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-dependencies</artifactId>
            <version>${spring-cloud.version}</version>
            <type>pom</type>
            <scope>import</scope>
          </dependency>
        </dependencies>
      </dependencyManagement>
      ```

### Loadbalanced:
- Let's say there are 3 servers of producers, then in normal service registry, it will always hit same server but we annotated with **@LoadBalanced**, then in round-robin approach, load will be balanced equally.
- With **LoadBalanced** annotation, now we don't need to use full urls also:
  ```http://localhost:8081/instance-info``` will become like ```http://PRODUCER/instance-info```. With this, we don't need which service is running on which port. All does matter is on which name, it got registered in eureka server.
- Here I have created Producer extra server on 8082, so now it is available on 8081 and 8082.
  ![alt text](images/CreateExtraServer.png)
- With old code setup, it will always hit either 8081 or 8082 but not like 8081 <-> 8082.
- #### Code setup for LoadBalanced:
  - ##### Rest Client
    ```java
    <!-- Config Setup -->

    @Configuration
    public class RestClientConfig {

        /**
        * Creates a load-balanced builder for requests addressed by Eureka service name.
        */
        @Bean
        @LoadBalanced
        @Scope("prototype")
        public RestClient.Builder loadBalancedRestClientBuilder() {
            return RestClient.builder();
        }

        /**
        * Provides the default non-load-balanced builder for framework HTTP clients, including Eureka.
        */
        @Bean
        @Primary
        @Scope("prototype")
        public RestClient.Builder restClientBuilder() {
            return RestClient.builder();
        }

        /**
        * Builds a client that resolves the PRODUCER service through Eureka and the load balancer.
        */
        @Bean
        public RestClient restClient(@LoadBalanced RestClient.Builder builder) {
            return builder.baseUrl("http://PRODUCER").build();
        }
    }

    <!-- Service Setup -->

    @Service
    @RequiredArgsConstructor
    public class ProviderRestClient {

        private final RestClient restClient;

        public String getInstanceInfo(){
    //        String url = "http://localhost:8081/instance-info";
            return restClient.get().uri("/instance-info")
                    .retrieve()
                    .body(String.class);
        }
    }

    <!-- Controller Setup: No change -->

    @RestController
    @RequestMapping("/api/rest-client")
    @RequiredArgsConstructor
    public class RestClientController {

        private final ProviderRestClient providerRestClient;

        @GetMapping
        public String getInstanceInfo(){
            return providerRestClient.getInstanceInfo();
        }
    }
    ```
    [RestClient](http://localhost:8080/api/rest-client) response will be like:
    ```text
    Instance served by PORT: 8081. Instance ID: 01f5d81e-193a-4ec2-9795-c850ed55b554
    Instance served by PORT: 8082. Instance ID: 259562a8-2ebf-47f2-b8e9-8d0897aeef52
    Instance served by PORT: 8081. Instance ID: 01f5d81e-193a-4ec2-9795-c850ed55b554
    Instance served by PORT: 8082. Instance ID: 259562a8-2ebf-47f2-b8e9-8d0897aeef52
    ```

- ##### Feign Client:
  - @FeignClient(name = "producer") is enough, it will automatically load balance.
  ```java
  <!-- Config Setup -->
  //@FeignClient(name = "Provider-Service", url = "http://localhost:8081")
  @FeignClient(name = "producer")
  public interface ProviderFeignClient {

      @GetMapping("/instance-info")
      String getInstanceInfo();
  }

  <!-- Controller Setup: No Change -->
  @RestController
  @RequestMapping("/api/feign")
  @RequiredArgsConstructor
  public class FeignController {

      private final ProviderFeignClient providerFeignClient;

      @GetMapping
      public String getInstanceInfo(){
          return providerFeignClient.getInstanceInfo();
      }
  }
  ```
  
  [FeignClient](http://localhost:8080/api/feign) response will be like:
  ```text
  Instance served by PORT: 8081. Instance ID: 01f5d81e-193a-4ec2-9795-c850ed55b554
  Instance served by PORT: 8082. Instance ID: 259562a8-2ebf-47f2-b8e9-8d0897aeef52
  Instance served by PORT: 8081. Instance ID: 01f5d81e-193a-4ec2-9795-c850ed55b554
  Instance served by PORT: 8082. Instance ID: 259562a8-2ebf-47f2-b8e9-8d0897aeef52
  ```

- ##### Web Client:
  ```java
  <!-- Configuration Setup: We have to Load balance Builder and has to send as param -->
  @Configuration
  public class WebClientConfig {

      @Bean
      @LoadBalanced
      public WebClient.Builder webClientBuilder() {
          return WebClient.builder();
      }

      @Bean
      public WebClient webClient(WebClient.Builder builder) {
          return builder.baseUrl("http://PRODUCER")
                  .build();
      }
  }

  <!-- Service Setup -->
  @Service
  @RequiredArgsConstructor
  public class ProviderWebClient {

      private final WebClient webClient;

      public Mono<String> getInstanceInfo() {
          return webClient.get()
                  .uri("/instance-info")
                  .retrieve()
                  .bodyToMono(String.class);
      }
  }

  <!-- Controller Setup: No change -->
  @RestController
  @RequiredArgsConstructor
  @RequestMapping("/api/web-client")
  public class WebClientController {

      private final ProviderWebClient providerWebClient;

      @GetMapping
      public Mono<String> getInstanceInfo(){
          return providerWebClient.getInstanceInfo();
      }
  }
  ```
  [WebClient](http://localhost:8080/api/web-client) response will be like:
  ```text
  Instance served by PORT: 8081. Instance ID: 01f5d81e-193a-4ec2-9795-c850ed55b554
  Instance served by PORT: 8082. Instance ID: 259562a8-2ebf-47f2-b8e9-8d0897aeef52
  Instance served by PORT: 8081. Instance ID: 01f5d81e-193a-4ec2-9795-c850ed55b554
  Instance served by PORT: 8082. Instance ID: 259562a8-2ebf-47f2-b8e9-8d0897aeef52
  ```

- ##### Http Interface:
  - Here I am just doing for WebClient one:
  - Previous Code is
    ```java
    @Configuration
    @RequiredArgsConstructor
    public class HttpInterfaceConfig {

        private static final String URL = "http://localhost:8081";

        @Bean
        public ProviderHttpInterface webClientHttpInterface() {
            // or WebClient...
            WebClient webClient = WebClient.create(URL);
            WebClientAdapter adapter = WebClientAdapter.create(webClient);
            HttpServiceProxyFactory factory = HttpServiceProxyFactory.builderFor(adapter).build();
            ProviderHttpInterface service = factory.createClient(ProviderHttpInterface.class);
            return service;
        }
    }
    ```
  - New Code is
    ```java
    <!-- Configuration Setup: Here WebClient is as same as "WebClientConfig" setup, either use that code or keep same code setup in this config but do not keep same code in both WebClient and HttpConfig because it will create 2 beans and server will crash. -->
    
    @Configuration
    @RequiredArgsConstructor
    public class HttpInterfaceConfig {

      private final WebClient webClient;

      @Bean
      public ProviderHttpInterface webClientHttpInterfaceLoadBalanced() {
          WebClientAdapter adapter = WebClientAdapter.create(webClient);
          HttpServiceProxyFactory factory = HttpServiceProxyFactory.builderFor(adapter).build();
          ProviderHttpInterface service = factory.createClient(ProviderHttpInterface.class);
          return service;
      }
    }

    <!-- ProviderHttpInterface: No change -->
    @HttpExchange
    public interface ProviderHttpInterface {

        @GetExchange("/instance-info")
        String getInstanceInfo();
    }

    <!-- HttpInterfaceController: No changes -->
    @RestController
    @RequiredArgsConstructor
    @RequestMapping("/api/http-interface")
    public class HttpInterfaceController {

        private final ProviderHttpInterface providerHttpInterface;
        @GetMapping
        public String getInstanceInfo(){
            return providerHttpInterface.getInstanceInfo();
        }
    }
    ```
    [Http-interface](http://localhost:8080/api/http-interface) response will be like:
     ```text
    Instance served by PORT: 8081. Instance ID: 01f5d81e-193a-4ec2-9795-c850ed55b554
    Instance served by PORT: 8082. Instance ID: 259562a8-2ebf-47f2-b8e9-8d0897aeef52
    Instance served by PORT: 8081. Instance ID: 01f5d81e-193a-4ec2-9795-c850ed55b554
    Instance served by PORT: 8082. Instance ID: 259562a8-2ebf-47f2-b8e9-8d0897aeef52
    ```

### Eureka Self-Preservation Mode:
- **What is Self-Preservation?**
  - Self-Preservation is a safety mechanism in Netflix Eureka Server that prevents Eureka from accidentally removing healthy service instances during network issues, temporary outages, or infrastructure problems.

  - Without self-preservation, Eureka may think services are down simply because heartbeats are not reaching the server and remove them from the registry.

- **Why does Eureka have Self-Preservation Mode?**
  - Self-Preservation is a protection mechanism in Eureka Server that prevents accidental removal of healthy service instances when heartbeats are missed due to network failures or infrastructure issues. 
  - When received heartbeats fall below a configurable threshold (default 85% of expected renewals), Eureka stops evicting instances to maintain service availability until normal heartbeat traffic resumes.
- **Why is it Needed?**
  - Consider this scenario:
    ```text
    Service A  ----X----> Eureka
    Service B  ----X----> Eureka
    Service C  ----X----> Eureka
    ```
  - A network issue prevents heartbeat messages from reaching Eureka.

  - **Without Self-Preservation**

    - Eureka receives no heartbeats.
    - Eureka assumes services are down.
    - Instances are evicted from the registry.
    - Clients can no longer discover services.
    - Entire microservice ecosystem may become unavailable.

  - **With Self-Preservation**
    - Eureka detects abnormal heartbeat loss.
    - Eureka stops evicting instances.
    - Existing registrations remain.
    - Services continue to communicate once the network recovers.
- **How It Works?**
  - Each client sends periodic heartbeats. Example:
    ```yaml
    eureka:
      instance:
        lease-renewal-interval-in-seconds: 30
    ```
  - Suppose
    ```text
    100 instances
    Heartbeat every 30 seconds
    ```
    - Expected renewals per minute:
      ```text
      100 × (60 / 30)
      = 200 heartbeats/minute
      ```
    - If Eureka receives less than:
      ```text
      200 × 0.85 = 170 heartbeats/minute
      ```
    then it enters self-preservation mode.

- #### Configurations for Self-Preservation:
  - Overall Configuration settings:
    ```yaml
    eureka:
      server:
        enable-self-preservation: true # If disabled, Eureka will evict instances immediately when heartbeats drop, which can be risky in unstable networks.
        self-preservation-percentage: 0.85 # This threshold is used to calculate the expected number of heartbeats per minute.
        eviction-interval-timer-in-ms: 60000 # A scheduler runs at this interval (every 60 seconds) to check for and evict expired instances based on the lease-expiration-duration setting. i.e How often Eureka checks for expired instances and removes them.
        renewal-threshold-update-interval-ms: 15*60*1000 # Every 15 minutes, Eureka recalculates the expected heartbeats per minute based on the current registry size. i.e How often Eureka recalculates the expected heartbeat threshold used for self-preservation mode.

      instance:
        lease-renewal-interval-in-seconds: 60 #This sets the interval at which a service instance sends a heartbeat (renewal) to the Eureka server. Spring Cloud Netflix commonly defaults this to 30 seconds unless overridden.
    ```
  - Eureka Client Settings [Microservice Side]:
    - Yaml changes:
      ```yaml
      eureka:
        client:
          # Registers this service with Eureka Server
          register-with-eureka: true

          # Downloads registry information from Eureka
          fetch-registry: true

        instance:
          # Sends heartbeat every 30 seconds
          lease-renewal-interval-in-seconds: 30

          # Instance is evicted if no heartbeat for 90 seconds
          lease-expiration-duration-in-seconds: 90

          # Service hostname: Auto-detected 
          # hostname: ${HOSTNAME:localhost}
          hostname: localhost
          
      ```
    - Flow Chart:
      ```text
      Heartbeat every 30 sec
              ↓
      No heartbeat received
              ↓
      After 90 sec lease expires
              ↓
      Eureka marks instance as expired
              ↓
      Eviction task removes instance
      ```
    - Rule of thumb:
      ```
      lease-expiration-duration > lease-renewal-interval

      Example:
      30 sec renewal
      90 sec expiration  ✅ Recommended
      ```
  - Eureka Server Settings:
    ```yaml
    eureka:
      server:
        # Prevents accidental mass removal of instances during network failures.
        enable-self-preservation: true

        # Cleanup task runs every 60 seconds
        eviction-interval-timer-in-ms: 60000

        # Expected heartbeat interval from clients
        expected-client-renewal-interval-seconds: 30

      instance:
        # Register using hostname instead of IP
        prefer-ip-address: false

        # Unique service instance identifier
        # instance-id: Auto-generated
        instance-id: ${spring.application.name}:${random.value}
    ```
  - Common Production Configuration:
    ```yaml
    spring:
      application:
        name: payment-service

    eureka:
      instance:
        prefer-ip-address: true
        instance-id: ${spring.application.name}:${server.port}

      client:
        register-with-eureka: true
        fetch-registry: true

      server:
        enable-self-preservation: true
        eviction-interval-timer-in-ms: 60000
        expected-client-renewal-interval-seconds: 30
    ```
  - [Eureka-App](http://localhost:8761/eureka/apps) will give response of all apps like
    ```xml
    <applications>
      <versions__delta>1</versions__delta>
      <apps__hashcode>UP_3_</apps__hashcode>
      <application>
        <name>PRODUCER</name>
        <instance>
          <instanceId>LIN-5CD537FZJK:producer:8081</instanceId>
          <hostName>LIN-5CD537FZJK</hostName>
          <app>PRODUCER</app>
          <ipAddr>10.211.224.64</ipAddr>
          <status>UP</status>
          <overriddenstatus>UNKNOWN</overriddenstatus>
          <port enabled="true">8081</port>
          <securePort enabled="false">443</securePort>
          <countryId>1</countryId>
          <dataCenterInfo class="com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo">
            <name>MyOwn</name>
          </dataCenterInfo>
          <leaseInfo>
            <renewalIntervalInSecs>30</renewalIntervalInSecs>
            <durationInSecs>90</durationInSecs>
            <registrationTimestamp>1794124296498</registrationTimestamp>
            <lastRenewalTimestamp>1794208397833</lastRenewalTimestamp>
            <evictionTimestamp>0</evictionTimestamp>
            <serviceUpTimestamp>1794124295802</serviceUpTimestamp>
          </leaseInfo>
          <metadata>
            <management.port>8081</management.port>
          </metadata>
          <homePageUrl>http://LIN-5CD537FZJK:8081/</homePageUrl>
          <statusPageUrl>http://LIN-5CD537FZJK:8081/actuator/info</statusPageUrl>
          <healthCheckUrl>http://LIN-5CD537FZJK:8081/actuator/health</healthCheckUrl>
          <vipAddress>producer</vipAddress>
          <secureVipAddress>producer</secureVipAddress>
          <isCoordinatingDiscoveryServer>false</isCoordinatingDiscoveryServer>
          <lastUpdatedTimestamp>1794124296498</lastUpdatedTimestamp>
          <lastDirtyTimestamp>1794124295670</lastDirtyTimestamp>
          <actionType>ADDED</actionType>
        </instance>
        <instance>
          <instanceId>LIN-5CD537FZJK:producer:8082</instanceId>
          <hostName>LIN-5CD537FZJK</hostName>
          <app>PRODUCER</app>
          <ipAddr>10.211.224.64</ipAddr>
          <status>UP</status>
          <overriddenstatus>UNKNOWN</overriddenstatus>
          <port enabled="true">8082</port>
          <securePort enabled="false">443</securePort>
          <countryId>1</countryId>
          <dataCenterInfo class="com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo">
            <name>MyOwn</name>
          </dataCenterInfo>
          <leaseInfo>
            <renewalIntervalInSecs>30</renewalIntervalInSecs>
            <durationInSecs>90</durationInSecs>
            <registrationTimestamp>1794124304544</registrationTimestamp>
            <lastRenewalTimestamp>1794208382874</lastRenewalTimestamp>
            <evictionTimestamp>0</evictionTimestamp>
            <serviceUpTimestamp>1794124304019</serviceUpTimestamp>
          </leaseInfo>
          <metadata>
            <management.port>8082</management.port>
          </metadata>
          <homePageUrl>http://LIN-5CD537FZJK:8082/</homePageUrl>
          <statusPageUrl>http://LIN-5CD537FZJK:8082/actuator/info</statusPageUrl>
          <healthCheckUrl>http://LIN-5CD537FZJK:8082/actuator/health</healthCheckUrl>
          <vipAddress>producer</vipAddress>
          <secureVipAddress>producer</secureVipAddress>
          <isCoordinatingDiscoveryServer>false</isCoordinatingDiscoveryServer>
          <lastUpdatedTimestamp>1794124304544</lastUpdatedTimestamp>
          <lastDirtyTimestamp>1794124303968</lastDirtyTimestamp>
          <actionType>ADDED</actionType>
        </instance>
      </application>
      <application>
        <name>CONSUMER</name>
        <instance>
          <instanceId>LIN-5CD537FZJK:consumer</instanceId>
          <hostName>LIN-5CD537FZJK</hostName>
          <app>CONSUMER</app>
          <ipAddr>10.211.224.64</ipAddr>
          <status>UP</status>
          <overriddenstatus>UNKNOWN</overriddenstatus>
          <port enabled="true">8080</port>
          <securePort enabled="false">443</securePort>
          <countryId>1</countryId>
          <dataCenterInfo class="com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo">
            <name>MyOwn</name>
          </dataCenterInfo>
          <leaseInfo>
            <renewalIntervalInSecs>30</renewalIntervalInSecs>
            <durationInSecs>90</durationInSecs>
            <registrationTimestamp>1794201971349</registrationTimestamp>
            <lastRenewalTimestamp>1794208396942</lastRenewalTimestamp>
            <evictionTimestamp>0</evictionTimestamp>
            <serviceUpTimestamp>1794201970832</serviceUpTimestamp>
          </leaseInfo>
          <metadata>
            <management.port>8080</management.port>
          </metadata>
          <homePageUrl>http://LIN-5CD537FZJK:8080/</homePageUrl>
          <statusPageUrl>http://LIN-5CD537FZJK:8080/actuator/info</statusPageUrl>
          <healthCheckUrl>http://LIN-5CD537FZJK:8080/actuator/health</healthCheckUrl>
          <vipAddress>consumer</vipAddress>
          <secureVipAddress>consumer</secureVipAddress>
          <isCoordinatingDiscoveryServer>false</isCoordinatingDiscoveryServer>
          <lastUpdatedTimestamp>1794201971349</lastUpdatedTimestamp>
          <lastDirtyTimestamp>1794201970769</lastDirtyTimestamp>
          <actionType>ADDED</actionType>
        </instance>
      </application>
    </applications>
    ```
  - [Eureka-App-Producer](http://localhost:8761/eureka/apps/PRODUCER) will give response of Producer app(s) like
    ```xml
    <application>
      <name>PRODUCER</name>
      <instance>
        <instanceId>LIN-5CD537FZJK:producer:8081</instanceId>
        <hostName>LIN-5CD537FZJK</hostName>
        <app>PRODUCER</app>
        <ipAddr>10.211.224.64</ipAddr>
        <status>UP</status>
        <overriddenstatus>UNKNOWN</overriddenstatus>
        <port enabled="true">8081</port>
        <securePort enabled="false">443</securePort>
        <countryId>1</countryId>
        <dataCenterInfo class="com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo">
          <name>MyOwn</name>
        </dataCenterInfo>
        <leaseInfo>
          <renewalIntervalInSecs>30</renewalIntervalInSecs>
          <durationInSecs>90</durationInSecs>
          <registrationTimestamp>1794124296498</registrationTimestamp>
          <lastRenewalTimestamp>1794208547974</lastRenewalTimestamp>
          <evictionTimestamp>0</evictionTimestamp>
          <serviceUpTimestamp>1794124295802</serviceUpTimestamp>
        </leaseInfo>
        <metadata>
          <management.port>8081</management.port>
        </metadata>
        <homePageUrl>http://LIN-5CD537FZJK:8081/</homePageUrl>
        <statusPageUrl>http://LIN-5CD537FZJK:8081/actuator/info</statusPageUrl>
        <healthCheckUrl>http://LIN-5CD537FZJK:8081/actuator/health</healthCheckUrl>
        <vipAddress>producer</vipAddress>
        <secureVipAddress>producer</secureVipAddress>
        <isCoordinatingDiscoveryServer>false</isCoordinatingDiscoveryServer>
        <lastUpdatedTimestamp>1794124296498</lastUpdatedTimestamp>
        <lastDirtyTimestamp>1794124295670</lastDirtyTimestamp>
        <actionType>ADDED</actionType>
      </instance>
      <instance>
        <instanceId>LIN-5CD537FZJK:producer:8082</instanceId>
        <hostName>LIN-5CD537FZJK</hostName>
        <app>PRODUCER</app>
        <ipAddr>10.211.224.64</ipAddr>
        <status>UP</status>
        <overriddenstatus>UNKNOWN</overriddenstatus>
        <port enabled="true">8082</port>
        <securePort enabled="false">443</securePort>
        <countryId>1</countryId>
        <dataCenterInfo class="com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo">
          <name>MyOwn</name>
        </dataCenterInfo>
        <leaseInfo>
          <renewalIntervalInSecs>30</renewalIntervalInSecs>
          <durationInSecs>90</durationInSecs>
          <registrationTimestamp>1794124304544</registrationTimestamp>
          <lastRenewalTimestamp>1794208532999</lastRenewalTimestamp>
          <evictionTimestamp>0</evictionTimestamp>
          <serviceUpTimestamp>1794124304019</serviceUpTimestamp>
        </leaseInfo>
        <metadata>
          <management.port>8082</management.port>
        </metadata>
        <homePageUrl>http://LIN-5CD537FZJK:8082/</homePageUrl>
        <statusPageUrl>http://LIN-5CD537FZJK:8082/actuator/info</statusPageUrl>
        <healthCheckUrl>http://LIN-5CD537FZJK:8082/actuator/health</healthCheckUrl>
        <vipAddress>producer</vipAddress>
        <secureVipAddress>producer</secureVipAddress>
        <isCoordinatingDiscoveryServer>false</isCoordinatingDiscoveryServer>
        <lastUpdatedTimestamp>1794124304544</lastUpdatedTimestamp>
        <lastDirtyTimestamp>1794124303968</lastDirtyTimestamp>
        <actionType>ADDED</actionType>
      </instance>
    </application>
    ```
  - [Eureka-App-Producer-InstanceID](http://localhost:8761/eureka/apps/PRODUCER/LIN-5CD537FZJK:producer:8081) will give response of Producer app with Instance ID = LIN-5CD537FZJK:producer:8081 like
    ```xml
    <instance>
      <instanceId>LIN-5CD537FZJK:producer:8081</instanceId>
      <hostName>LIN-5CD537FZJK</hostName>
      <app>PRODUCER</app>
      <ipAddr>10.211.224.64</ipAddr>
      <status>UP</status>
      <overriddenstatus>UNKNOWN</overriddenstatus>
      <port enabled="true">8081</port>
      <securePort enabled="false">443</securePort>
      <countryId>1</countryId>
      <dataCenterInfo class="com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo">
        <name>MyOwn</name>
      </dataCenterInfo>
      <leaseInfo>
        <renewalIntervalInSecs>30</renewalIntervalInSecs>
        <durationInSecs>90</durationInSecs>
        <registrationTimestamp>1794124296498</registrationTimestamp>
        <lastRenewalTimestamp>1794208788204</lastRenewalTimestamp>
        <evictionTimestamp>0</evictionTimestamp>
        <serviceUpTimestamp>1794124295802</serviceUpTimestamp>
      </leaseInfo>
      <metadata>
        <management.port>8081</management.port>
      </metadata>
      <homePageUrl>http://LIN-5CD537FZJK:8081/</homePageUrl>
      <statusPageUrl>http://LIN-5CD537FZJK:8081/actuator/info</statusPageUrl>
      <healthCheckUrl>http://LIN-5CD537FZJK:8081/actuator/health</healthCheckUrl>
      <vipAddress>producer</vipAddress>
      <secureVipAddress>producer</secureVipAddress>
      <isCoordinatingDiscoveryServer>false</isCoordinatingDiscoveryServer>
      <lastUpdatedTimestamp>1794124296498</lastUpdatedTimestamp>
      <lastDirtyTimestamp>1794124295670</lastDirtyTimestamp>
      <actionType>ADDED</actionType>
    </instance>
    ```




## Observability
- Observability is the ability to understand the internal state of a system by analyzing the data it produces like: logs, metrics and traces.
- Observability ensure that a microservices system **health**, **fast** and **reliable**.
- **Monitoring vs Observability**
  | Faeture | Monitoring | Observability |
  | --- | --- | --- |
  |Definition| Watching system health & performance| Understanding why things happen |
  | Approach| Collect predefined data| Explores unknown issues |
  | Example| Checking if a server is running| Debugging why a request failed|
- Monitoring is like a smoke detector whereas Observability is like an investigation.
#### Three Pillars of  Observability:
  - Logs
  - Metrics and 
  - Traces

##### Logs: What Happened
- Logs are text-based records of events happening in a system.
- Tools for logs:
  - ELK Stack (Elasticsearch, Logstash, Kibana)
  - Splunk
- Example:
  - In a food delivery app, a log might look like this:
    ```text
    [2025-01-29 12:00:15] INFO OrderService: Order ID 1234 placed successfully.

    [2025-01-29 12:00:20] ERROR PaymentService: Payment failed for Order ID 1234.
    ```
- ###### Logging in Mircoservices
  - Why they are important:
    - debuggin issues
    - tracking user activities
    - performance monitoring
    - security auditing
  - Types of Logging:
    - **Normal Logging**
      - Each microservice writes logs in separate files, but searching for an issue requires checking logs in multiple places.
    - **Centralized Logging**
      - Here we collect logs from all services into one central system like:
        - **Elastic Search** + **Kibana** (ELK Stack)
        - **Loki** + **Grafana**
  - Best Practices in Logging:
    - Always use structured Logging:
      - Structured logs are easier to search in centralized logging systems.
    - Use the right log level:
      - use **INFO** for general events (User login, Order placed).
      - use **DEBUG** for developement testing.
      - use **ERROR** only for real failures.
    - Filter Sensitive Data in Logs:
      - Never expose sensitive data in logs.
  - Understanding Logging in Springboot
    ```text
    [Your Code] ---------------> logger.info("Message");
        ↓
    [SLF4J (Logging Facade)] --> Acts as a middleman
        ↓
    [Logging Framework] -------> Logback (Default), Log4j, JUL
        ↓
    [Log Output] --------------> Console, File etc.
    ```
    | Component | Role |
    | --- | --- |
    | SLF4J (Simple Logging Facade for Java) | **Interface (middleman)** for logging. It forwards logs to the actual logging framework. |
    |**Logback** (Default in Spring Boot)| **Processes logs**, applies formatting, filtering, and decides where to send logs. |
    |**Log Output** | The final destination for logs (**Console, File, Database, etc.**).|
    
    - jbjhbj
##### Metrics: How is the System Performing
- Metrics are numerical values or quantitative measurements that used to track system performance, health and behaviour of a system over time.
- They measure 
  - Performance Monitoring: how fast our services are responding, 
  - how much memory they're using
  - how many requests they're handling
  - Troubleshooting & Debugging: whether there are any errors or failures.
  - Scalability
- Tools for metrics are:
  - Prometheus + Grafana
  - Datadog
  - New Relic
- Example:
  - In a video streaming app, some important metrics could be:
    - CPU usage: 80% (is system overloaded?)
    - Response Time: 500ms (Are users experiencing delays?)
    - Error rate: 5% (Are too many requests failing?)
- Flowchart
  ```
  Microservices [Our Applications]
        ↓
  Prometheus [Metrics Collection]
        ↓
  Grafana [Visualizing Metrics]
        ↓
  Alerts [Optional]
  ```
##### Traces: How Requests Flow Through the System
- Traces track how a request moves across multiple microservices.
- Tools for Traces:
  - Zipkin
  - Jaegar
  - Open Telemetry
- Example:
  - In a ride-sharing app (like UBER), when a user books a ride, the request passes through multiple services:
    - **User Service** (Verify User)
    - **Ride Service** (Find Available drivers)
    - **Payment Service** (Process Payment)
    - **Notification Service** (Send Confirmation)

#### Why Observability is critical in Microservices:
- Finding Problems faster
- Improving Performance: With Metrics we can deal this
- Better Debugging
- Scaling Efficiently

## Centralised Logging:
- ### Grafana Loki Architecture
  - Grafana Loki is used to collect, store, and visualize application logs from multiple services in one centralized location.

  - **Architecture Components:**
    1. **Application:** Spring Boot microservices generate application logs.
    2. **Promtail / Grafana Alloy:** Collects logs from application log files and forwards them to Loki.
    3. **Loki:** Stores and indexes log labels, making it easy to search and filter logs.
    4. **Grafana:** Provides a dashboard to view, search, and analyze logs using LogQL.

- ### Logging Flow
  1. Applications generate logs.
  2. Log collectors read logs from application files.
  3. Logs are forwarded to Loki.
  4. Loki stores the logs.
  5. Grafana connects to Loki as a data source.
  6. Developers use Grafana dashboards and LogQL queries to search and monitor logs.

- ### Architecture Overview
  ```text
  Spring Boot Microservices
            ↓
    Application Logs
            ↓
    Grafana Alloy
    (Log Collector)
            ↓
        Loki
    (Log Storage)
            ↓
        Grafana
    (Visualization)
            ↓
      Log Dashboards
  ```
- ### Benefits

  - Centralized logging from multiple microservices.
  - Easy searching and filtering of logs.
  - Faster debugging and issue tracking.
  - Monitoring application errors in one place.
  - Reduced need to access individual service logs.

- ### Local Setup
  - Follow the official [Grafana Loki Quick Start Guide](https://grafana.com/docs/loki/latest/get-started/quick-start/quick-start/) to set up Loki and Grafana on the local machine.
  - Configure the log collector to forward application logs to Loki.
  - Add Loki as a data source in Grafana.
  - Use LogQL to query and visualize application logs.
  - If you want to experiment with Loki, you can run Loki locally using the Docker Compose file that ships with Loki.
  - It runs Loki in the simple scalable deployment mode and includes a sample application to generate logs.

- ### Run Loki locally
  - The Docker Compose configuration runs the following components, each in its own container:

    - **flog**: which generates log lines. flog is a log generator for common log formats.

    - **Grafana Alloy**: which scrapes the log lines from flog, and pushes them to Loki through the gateway. It runs on **http://localhost:12345/**
      ![GrafanaAlloy](images/GrafanaAlloy.png)
    - **Gateway (nginx)** which receives requests and redirects them to the appropriate container based on the request’s URL.

    - **Loki read component**: which runs a Query Frontend and a Querier.

    - **Loki write component**: which runs a Distributor and an Ingester.

    - **Loki backend component**: which runs an Index Gateway, Compactor, Ruler, Bloom Planner (experimental), Bloom Builder (experimental), and Bloom Gateway (experimental).

    - **Minio**: which Loki uses to store its index and chunks.

    - **Grafana**: which provides visualization of the log lines captured within Loki. Grafana cluster runs on **http://localhost:3000/**
    ![Grafana Cluster](images/GrafanaCluster.png)
    - **Flow Chart**
    ![GrafanaFlowChart](images/GrafanaFlowChart.png)
- After running all commands from setup, in docker, it will be like:
  ![DockerImages](images/LokiDockerSetup.png)

- Already Docker Compose file is there, then run like
  ```cd C:\Users\EDIUS X\Desktop\gomad\microservices\logging\evaluate-loki; docker compose up -d```
- ### Setting Up Micrometer and Prometheus with Grafana for Metrics Collection in springboot.
  - **Dependency needed** is:
    - Prometheus: Expose Micrometer metrics in Prometheus format, an in-memory dimensional time series database with a simple built-in UI, a custom query language, and math operations.
      ```xml
      <dependency>
        <groupId>io.micrometer</groupId>
        <artifactId>micrometer-registry-prometheus</artifactId>
        <scope>runtime</scope>
      </dependency>
      ```
    - Actuator
  - **Micrometer**
    - Micrometer is a metrics library that provides monitoring for JVM based application.
    - It acts as a bridge between springboot actuator amd monitoring systems like Prometheus, Grafana i.e it takes data from actator and transfer it to prometheus.
  - Configure to create logs in files by 
    ```yaml
    logging:
      level:
        root: INFO
      file:
        name: C:/Users/EDIUS X/Desktop/gomad/microservices/logging/logs/${spring.application.name}-${server.port}.log
        <!-- name: C:/Users/EDIUS X/Desktop/gomad/microservices/logging/logs/${spring.application.name}.log -->
      logback:
        rollingpolicy:
        max-file-size: 5MB
        max-history: 7
    ```
    - It will create files like 
      - logging/logs/producer-8081.log
      - logging/logs/producer-8082.log
      - logging/logs/consumer.log
  - created **evaluate-prometheus** folder which could setup
    - docker setup using **docker-compose.yml**
    - grafana setup
    - prometheus
    - alloy and loki setup
  - Commands to run for this setup:
    ```powershell
    C:\Users\EDIUS X\Desktop\gomad\microservices\logging\evaluate-prometheus
    docker compose down -v
    docker compose up -d
    ```
  - [Prometheus](http://localhost:9090/) available here.
    ![Prometheus](images/PrometheusDashboard.png)
    ![GrafanaLoki](images/GrafanaLoki.png)
- ### Adding Existing Grafana Monitoring Dashboards:
  - [Grafana Dashboards](https://grafana.com/grafana/dashboards)
  - Example: [JVM Micrometer](https://grafana.com/grafana/dashboards/4701-jvm-micrometer/)
    - Get Dashboard ID
    - Dashboard > Import Dashboard > Copy Dashboard ID > Load > Add Data Source > Import
- ### Adding Custom Grafana Monitoring Dashboard:
  - New Dashboard > Panel > Configure Visualization > Select Metrics & Filters > Configure Title and other settings > Save.
- ### Distributed Tracing in Mircoservices:
  - A way to track requests as they move through **different services** in a microservice architecture.
  - Flow will be like:
    ``` 
    [Client]
      |__[Microservice-1 (Span ID-1, TRACE_ID_1)] 
          |__[Microservice-2 (Span ID-2, TRACE_ID_1)]  
              |__[Microservice-3 (Span ID-3, TRACE_ID_1)]
    ```
    - so for each service, there will be separate span id, but trace id will be same across the entire request from start to end.
  - Example:
    ```
    Order Places [Trace ID: 12345]
    |-- Order Service [Span: 1]
    |   |-- Payment Service [Span: 2]
    |   |-- Inventory Service [Span: 3]
    |   |-- Notification Service [Span: 4]
    |
    |-- Database service [Span: 5]
    ```
  - Benefits:
    - Find Performance issues.
    - Debugging Failures
    - Improve Reliability
    - Optimize Microservices
  - **Zipkin** is a tool to achieve this distributed tracing.
- #### Distributed Tracing with Zipkin:
  - Zipkin is an open-source distributed tracing system that collects timing data to help troubleshoot latency and errors in microservices architectures.
  - Docker setup:
    - Direct command:
      ```powershell
      docker run -d -p 9411:9411 openzipkin/zipkin
      ```
    - Compose setup: [Added in C:\Users\EDIUS X\Desktop\gomad\microservices\logging\evaluate-prometheus\docker-compose.yml]
      ```yaml
      zipkin:
        image: openzipkin/zipkin
        container_name: zipkin
        ports:
          # Port used for the Zipkin UI and HTTP Api
          - 9411:9411
        networks:
          - loki
      ```
    - [Zipkin Home Page](http://localhost:9411/zipkin/):
      ![ZipKin Home Page](images/ZipKin.png)
  - Springboot Setup:
    - Now Zipkin is running on 9411
    - Dependency needed is **Zipkin**, **actuator** and keep in consumer and producer
      ```xml
      <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-zipkin</artifactId>
      </dependency>
      ```
    - In application.yml
      ```yaml
      management:
        endpoints:
          web:
            exposure:
              include: "*"
        tracing:
          sampling:
            probability: 1.0
      ```
    - Code Setup is: In rest client, we need to make some changes to inject span and trace-id, so RestClient code will be updated as follows and this template can be used for others.
      ```java
      package com.gomad.consumer.rest_client;

      <!-- Zipkin Setup -->
      import io.micrometer.observation.ObservationRegistry;
      import io.micrometer.tracing.Tracer;
      import io.micrometer.tracing.propagation.Propagator;
      <!-- Zipkin Setup -->

      import org.springframework.beans.factory.annotation.Autowired;
      import org.springframework.cloud.client.loadbalancer.LoadBalanced;
      import org.springframework.context.annotation.Bean;
      import org.springframework.context.annotation.Configuration;
      import org.springframework.context.annotation.Primary;
      import org.springframework.context.annotation.Scope;
      import org.springframework.http.client.ClientHttpRequestInterceptor;
      import org.springframework.web.client.RestClient;

      @Configuration
      public class RestClientConfig {

          <!-- Zipkin Setup -->

          @Autowired(required = false)
          private ObservationRegistry observationRegistry;

          @Autowired(required = false)
          private Tracer tracer;

          @Autowired(required = false)
          private Propagator propagator;
          
          <!-- Zipkin Setup -->

          /**
          * Creates a load-balanced builder for requests addressed by Eureka service name.
          */
          @Bean
          @LoadBalanced
          @Scope("prototype")
          public RestClient.Builder loadBalancedRestClientBuilder() {
              RestClient.Builder builder = RestClient.builder();

              <!-- Zipkin Setup -->
              if(observationRegistry != null){
                  builder.requestInterceptor(createTrackingInterceptor());
              }
              <!-- Zipkin Setup -->

              return builder;
          }


          <!-- Zipkin Setup -->
          private ClientHttpRequestInterceptor createTrackingInterceptor() {
              return ((request, body, execution) -> {
                  if(tracer != null
                      && propagator != null
                          && tracer.currentSpan() != null
                  ){
                      propagator.inject(
                              tracer.currentTraceContext().context(),
                              request.getHeaders(),
                              (carrier, key, value) -> carrier.add(key, value)
                              );
                  }
                  return execution.execute(request, body);
              });
          }
          <!-- Zipkin Setup -->

          /**
          * Provides the default non-load-balanced builder for framework HTTP clients, including Eureka.
          */
          @Bean
          @Primary
          @Scope("prototype")
          public RestClient.Builder restClientBuilder() {
              return RestClient.builder();
          }

          /**
          * Builds a client that resolves the PRODUCER service through Eureka and the load balancer.
          */
          @Bean
          public RestClient restClient(@LoadBalanced RestClient.Builder builder) {
              return builder.baseUrl("http://PRODUCER").build();
          }
      }
      ```
    - Accessed [Consumer_Rest_Client_Endpoint](http://localhost:8080/api/rest-client) which uses Producer. Now in zipkin:
      ![Rest_Client](images/RestClientZipkin.png)
      ![RestClientZipkinSpanTrace](images/RestClientZipkinSpanTrace.png)
      ![Dependency](images/Zipkin_Dependency.png)
  - #### Zipkin with Grafana:
    - Add Zipkin as datasource.
      - url is: http://zipkin:9411/
      - Zipkin container and grafana should be in same network i.e docker network which I maintained in docker-compose.yml
      ![Zipkin_Grafana_Setup](images/Zipkin_Grafana_setup.png)
      ![TraceID_Checking_Zipkin_Grafana](images/TraceID_Checking_Zipkin_Grafana.png)

## API Gateways:
- An API Gateway is a single entry point (reverse proxy) that sits between clients (web apps, mobile apps) and backend services (microservices), managing, routing, and securing all API requests.
- **Why Use an API Gateway?**:
  - Without an API Gateway, clients must talk directly to multiple microservices, leading to exposed internal architectures, duplicated security logic, and complex client code. 
  - An API Gateway solves this by decoupling the client from backend complexity.
- **Core Functions**
  - **Request Routing:** Directs incoming requests to the appropriate backend microservice based on the URL path, headers, or HTTP method (e.g., /users → User Service, /orders → Order Service).
  - **Authentication & Authorization:** Verifies user identity (via JWT, OAuth2, or API keys) at the edge before forwarding requests to internal services.
  - **Rate Limiting & Throttling:** Protects backend services from traffic spikes and DDoS attacks by restricting how many requests a client can make in a given timeframe.
  - **Protocol Translation:** Converts external protocols (like HTTP/REST) into internal protocols (like gRPC or AMQP) used by microservices.
  - **Response Aggregation:** Combines data from multiple microservices into a single response to reduce client round-trips (often used in the Backend for Frontend (BFF) pattern).
  - **Caching & Load Balancing:** Caches frequent responses to lower latency and distributes traffic across multiple instances of a service.
  - **Logging & Monitoring:** Centralizes request metrics, tracing, and error logs in one place.
- **API Gateway vs. Load Balancer vs. Reverse Proxy**
  | Feature	| Reverse Proxy | Load Balancer	| API Gateway |
  | --- | --- | --- | --- |
  | Primary Role | Forwards requests to servers, handles SSL/caching | Distributes traffic evenly across server instances |	Manages, routes, secures, and transforms API traffic |
  | OSI Layer	| Layer 4 or Layer 7	| Usually Layer 4 (Transport) or Layer 7 (Application)	| Layer 7 (Application) |
  | API-Aware? |	No (routes by basic URLs/IPs)	| No (routes by server health/load)	| Yes (understands JWTs, JSON, rate limits, API versions) |

- **Common Pros & Cons**
  - **Pros:**
    - Simplifies client-side code (one URL instead of dozens) and thus encapsulates internal system architecture.
    - Centralizes cross-cutting concerns (auth, logging, CORS).
    - Allows backend microservices to be refactored or split without breaking clients.
    - handle cross-cutting concerns like security, load balancing, rate limiting and analytics.
    - can authenticate incoming requests  and pass only valid requests to services.
    - can aggregate responses from different microservices.
  - **Cons:**
    - Single Point of Failure: If the gateway goes down, the entire API goes down (must be deployed with high availability).
    - Added Latency: Introduces an extra network hop for every request.
    - Bottleneck Risk: Putting too much business logic inside the gateway makes it hard to maintain.
- **Popular API Gateway Tools**
  - **Cloud-Managed:** 
    - AWS API Gateway, Azure API Management, Google Cloud Apigee.
  - **Open-Source / Self-Hosted:** Kong, NGINX, Envoy, Traefik, Apache APISIX.
  - **Framework-Specific:** Spring Cloud Gateway (Java), Ocelot (.NET), Express Gateway (Node.js).
- API Gateway Patterns:
  - Backend For Frontend [BFF]:
    - When different clients need different url hitting and different responses, use this kind of.
    ![Backend For Frontend](images/BFF.png)
  - Single Entry Point:
    ![Single Entry Point](images/SEP.png)
  - Aggregation Gateway:
    - Gateway Aggregation combines data from multiple microservices into a single response, reducing the number of requests made by clients.

    - Unified Access: Collects data from multiple services and exposes it through a single endpoint.
    - Improved Performance: Reduces network calls and decreases client-side complexity.
    - Example: In an e-commerce application, the gateway combines product details, inventory status, and customer reviews from different services into a single response. This allows the client to retrieve all required information with one API call.

- Best Practices for API Gateways:
  - **Use Load Balancing**
    - never hardcode urls and use lb://* kind of urls 
    - so this could help to route onto multiple instances else it will access only one instance.
  - **Implement Authentication & Security**.
  - **Handle Errors Gracefully**.
    - if one instance is down, instead of crashing, handle them gracifully with fallbacks.

- Code setup in Gateway:
  - Dependencies needed are:
    - Reactive Gateway [Spring Cloud Routing]
      - Provides a simple, yet effective way to route to APIs in reactive applications. Provides cross-cutting concerns to those APIs such as security, monitoring/metrics, and resiliency.
    - Eureka [To register and access services with service Name]
    - Client Config [if we want to setup config from config server]
    - Zipking [For Distributed Logging]
  - We can configure routing through yml:
    ```yaml
    spring:
        cloud:
          gateway:
            server:
              webflux:
                routes:

                  # Consumer route
                  - id: consumer
      #              uri: http://localhost:8080
                    uri: lb://CONSUMER
                    predicates:
                      - Path=/rest-client/**,/api/feign/**,/api/web-client/**,/api/http-interface/**
                    filters:
                        - "RewritePath=/rest-client(?<segment>/?.*), /api/rest-client${segment}"
                  # Producer route
                  - id: producer
                    uri: lb://PRODUCER
                    predicates:
                      - Path=/instance-info/**
                  # Route for Eureka Dashboard
                  - id: eureka
                    uri: http://localhost:8761
                    predicates:
                      - Path=/eureka/main
                    filters:
                      - SetPath=/

                  # Route for Eureka Static Resources (CSS, JS, fonts, images)
                  - id: eureka-server-static
                    uri: http://localhost:8761
                    predicates:
                      - Path=/eureka/**
    ```
    - Notes:
      - Each routing configuration will be like:
        ```yaml
        # Producer route
        spring:
          cloud:
            gateway:
              server:
                webflux:
                  routes:
                    - id: producer
                      uri: lb://PRODUCER
                      predicates:
                        - Path=/instance-info/**
        ```
      - Always use lb i.e loadbalancer instead of hardcoded urls.
        ```yaml
        <!-- uri: http://localhost:8080 -->
        uri: lb://CONSUMER
        ```
      - Actual route is /api/** but user need to hit without "api", but we have to accept and have to again add "/api/" and then we have to route like:
        ```yaml
        predicates:
          - Path=/rest-client/**,/api/feign/**,/api/web-client/**,/api/http-interface/**
        filters:
            - "RewritePath=/rest-client(?<segment>/?.*), /api/rest-client${segment}"
        ```
        - Here actual url is: /api/rest-client but user will hit /rest-client only, and then we append /api and route to /api/rest-client.
      - Eureka setup:
        - Actual eureka url is **http://localhost:8761/** but we want to route on gateway and url is **http://localhost:5000/eureka/main** and config setup we need to done and also css won't apply as they are static files.
          ```yaml
          # Route for Eureka Dashboard
          - id: eureka
            uri: http://localhost:8761
            predicates:
              - Path=/eureka/main
            filters:
              - SetPath=/

          # Route for Eureka Static Resources (CSS, JS, fonts, images)
          - id: eureka-server-static
            uri: http://localhost:8761
            predicates:
              - Path=/eureka/**
          ```








  - We can configure routing through Java coding also and it is preferable since it is more flexible and code is like:
    ```java
    package com.gomad.gateway;

    import org.springframework.cloud.gateway.route.RouteLocator;
    import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
    import org.springframework.context.annotation.Bean;
    import org.springframework.context.annotation.Configuration;

    @Configuration
    public class RoutingConfig {

        @Bean
        public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
            return builder.routes()
                    .route("consumer",
                            r -> r
                                    .path("/rest-client/**", "/api/feign/**", "/api/web-client/**", "/api/http-interface/**")
                                    .filters(f -> f.rewritePath("/rest-client(?<segment>/?.*)", "/api/rest-client${segment}"))
                                    .uri("lb://CONSUMER"))
                    .route("producer", r -> r.path("/instance-info/**").uri("lb://PRODUCER"))
                    .route("eureka", r -> r
                            .path("/eureka/main")
                            .filters(f -> f.rewritePath("/eureka/main", "/"))
                            .uri("http://localhost:8761"))
                    .route("eureka-server-static", r -> r.path("/eureka/**").uri("http://localhost:8761"))
                    .build();
        }
    }
    ```
      - Notes:
        - Simple One setup of routing will be like:
          ```java
          @Bean
          public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
              return builder.routes()
                      .route(
                        "producer", 
                         r -> r
                          .path("/instance-info/**")
                          .uri("lb://PRODUCER")
                      )                      
                      .build();
          }
          ```
        - For eureka setup to change from http://localhost:8761/ to http://localhost:5000/eureka/main will be like: 
          ```java
          <!-- Eureka Setup -->
          .route("eureka", r -> r
                  .path("/eureka/main")
                  <!-- To rewrite url path -->
                  .filters(f -> f.rewritePath("/eureka/main", "/"))
                  .uri("http://localhost:8761"))
          <!-- Eureka Static Path Setup -->
          .route("eureka-server-static", r -> r.path("/eureka/**").uri("http://localhost:8761"))
          ```
        - Actual route is /api/** but user need to hit without "api", but we have to accept and have to again add "/api/" and then we have to route like:
          ```java
          .route("consumer",
                  r -> r
                    .path("/rest-client/**")
                    <!-- Filter and rewrite path -->
                    .filters(f -> f.rewritePath("/rest-client(?<segment>/?.*)", "/api/rest-client${segment}"))
                    .uri("lb://CONSUMER"))
          ```
## Fault Tolerance:
- Ability to continue operating without interruption.
- **Need for Fault Tolerance**:
  - Fault Isolation: if one microservice is down, it shouldn't hamper entire application.
  - Network Latency: due to network calls, there might be some latency and it could lead to errors
  - Deployment issues: during deployment, that particular microservice would be down for sometime.
  - Increased Complexity: with multiple microservices, developers might face unseen issues.
  - Elasticity: it talks about how well microservices can scale independently based on demand.
  - Tolerating External Failures: microservices, which are calling third party apis, which are causing issues, then that microservices will be impacted.
  - Note: So while building distributed systems, then fault tolerance might be considered.
- **Failures in Microservices**
  - **Network Failures**
    - **What and why?**
      - Networks can fail because of bad connections, traffic overload, hardware issues
      - **How to handle it?**
        - **Retry Mechanism:** Try again a few times before giving up. If the Payment Service doesn't respond, wait 2 seconds and try again.
        - **Timeouts:** Don't wait forever. Stop waiting after 3-5 seconds and show a message.
        - **Fallback Response:** Show a friendly message like: "Payment service is currently unavailable. Please try again later."
  - **Service Unavailability**
    - **What and why?**
      - A microservice stops working completely because crashes, maintenance, server failures.
    - **How to handle it?**
      - **Circuit Breaker Pattern:** If a service keeps failing, stop calling it for some time and show a message.
      - **Load Balancing:** Have multiple copies of a service so if one crashes, another can handle the request.
      - **Service Discovery:** Use tools like Eureka to find healthy services and avoid calling the broken ones.
  - **High Latency Issues**
    - **What and why?**
      - Some services take too long to respond because of too many requests, slow database queries, external API delays
    - **How to handle it?**
      - **Caching:** Store frequently used data (like product details) in memory (Redis, Hazelcast) so it loads instantly.
      - **Asynchronous Processing:** Instead of making the user wait, send the request to a queue (Kafka, RabbitMQ) and process it in the background.
      - **Timeouts & Fallbacks:** If the service is slow, stop waiting after 3-5 seconds and show a default list of products.
- ### Resilience4j:
  - **Resilience**: Ability or capacity to recover quickly from difficulties.
  - Resilience4j Techniques:
    - **Retries:** Automatically re-executes a failed operation a set number of times to overcome transient network or service glitches.
    - **Rate Limiting:** Restricts the number of requests a service accepts within a given time window to prevent overload and ensure fair usage.
    - **Bulkheads:** Isolates resources (such as thread pools or concurrent calls) per service so a failure in one component does not exhaust resources for others.
    - **Circuit Breakers:** Monitors failure rates and temporarily blocks calls to a failing service to prevent cascading failures and allow recovery time.
    - **Fallbacks:** Provides an alternative response or default behavior when a primary operation fails after resilience mechanisms are triggered.
    - **Timeouts:** Sets a maximum wait time for a response before aborting the call so slow dependencies do not block threads indefinitely.
    - **Graceful Degradation:** Maintains core system functionality with reduced features or partial data when non-critical components fail.
- **Why Resilience ?**
  - Resilience4J is a lightweight, easy to use fault library.
  - Easy integration with spring boot.
  - Built for functional programming paradigms.
- **Resilience4j modules**:
  - Retry Module
  - RateLimiter
  - Bulkhead
  - CircuitBreaker
  - #### Retry Module:
    - It's not uncommon for a network call or a method invocation to fail temporarily.
    - We might want to retry the operation a few times before giving up.
    - Retry module enables to easily implement retry logic in our applications.
  - #### RateLimiter:
    - We might have a service which can handle only a certain number of requests in given time
    - RateLimiter module allows us to enforce restrictions and protect our services from too many requests
  - #### Bulkhead:
    - Isolate failures and prevents them from cascading through the system.
    - Limit the amount of parallel executions or concurrent calls to prevent system resources from being exhausted.
  - #### CircuitBreaker:
    - Used to prevent a network or service failure from cascading to other services.
    - It 'trips' or opens & prevents further calls to the service.
  - ##### Dependencies needed are:
    - Resilience4j:
      ```xml
      <dependency>
        <groupId>org.springframework.cloud</groupId>
        <artifactId>spring-cloud-starter-circuitbreaker-resilience4j</artifactId>
      </dependency>
      ```
    - Actuator: to check health of application.
    - AOP: to intercept methods and classes.
- #### CircuitBreaker Code setup:
  - ##### At Microservice Level:
    - in application.yml of consumer:
      ```yaml
      # Actuator related configurations
      management:
        # to enable all routes
        endpoints:
          web:
            exposure:
              include: "*"
        # To give more info about health router
        endpoint:
          health:
            show-details: always

      # Circuit Breaking Config:
      resilience4j:
        circuitbreaker:
          instances:
            productService:
              # Exposes Circuit Breaker status (UP, DOWN, OPEN, CLOSED, HALF_OPEN)
              # through Spring Boot Actuator health endpoint.
              registerHealthIndicator: true

              # Number of calls to consider when calculating the failure rate.
              # Here, the last 10 calls are tracked.
              slidingWindowSize: 10

              # Minimum number of calls required before calculating the failure rate.
              # Circuit Breaker will not open until at least 5 calls are recorded.
              minimumNumberOfCalls: 5

              # Number of test calls allowed when the Circuit Breaker moves
              # from OPEN to HALF_OPEN state.
              permittedNumberOfCallsInHalfOpenState: 3

              # Time the Circuit Breaker stays in OPEN state before transitioning
              # to HALF_OPEN and allowing test requests.
              waitDurationInOpenState: 10s

              # Failure percentage threshold.
              # If 50% or more of the monitored calls fail,
              # the Circuit Breaker transitions to OPEN state.
              failureRateThreshold: 50

              # Automatically transitions from OPEN to HALF_OPEN after
              # waitDurationInOpenState without requiring a new request.
              automaticTransitionFromOpenToHalfOpenEnabled: true

              # Uses a fixed number of calls (slidingWindowSize)
              # to calculate the failure rate.
              # Alternative: time_based (e.g., last 60 seconds).
              slidingWindowType: count_based
      ```
  
    - Here Consumer is accessing Producer [Which I stopped intentionally, so no producer is avaiable.]
      ```java
      package com.gomad.consumer.rest_client;

      import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;

      @Service
      @RequiredArgsConstructor
      public class ProviderRestClient {

          private final RestClient restClient;

         @CircuitBreaker(name = "producerService", fallbackMethod = "getInstanceInfoFallback")
          public String getInstanceInfo(){
              return restClient.get().uri("/instance-info")
                      .retrieve()
                      .body(String.class);
          }

          public String getInstanceInfoFallback(Throwable throwable){
              return "No instances available for PRODUCER";
          }
      }
      ```
      - getInstanceInfoFallback method should take all parameters of getInstanceInfo and extra throwable or Exception will be taken, then only on exception, ```"No instances available for PRODUCER"``` will be returned on producer service is down.
      - @CircuitBreaker(name = "producerService", fallbackMethod = "getInstanceInfoFallback")
        - name should be same as given in yml config like below:
          ```yaml
          resilience4j:
            circuitbreaker:
              instances:
                productService:
                  ..............
          ```
    - Now on accessing Consumer Rest Client api will return fallback like:
      ![CircuitBreakerAtServiceLevel](images/CircuitBreakerAtServiceLevel.png)
    - When fallback is not there, then some 500 internal server message will be returned.
  - ##### At Gateway level:
    - We will configure circuit breaker here means, when service is down, when we access from gateway, it checks for instance from eureka and if it is not found, it will return fallback. Configuration will be like as follows:
    - Yaml configuration is:
      ```yaml
      # Circuit Breaking Config:
      resilience4j:
        circuitbreaker:
          instances:
            eComGatewayService:
              # Exposes Circuit Breaker status (UP, DOWN, OPEN, CLOSED, HALF_OPEN)
              # through Spring Boot Actuator health endpoint.
              registerHealthIndicator: true

              # Number of calls to consider when calculating the failure rate.
              # Here, the last 10 calls are tracked.
              slidingWindowSize: 10

              # Minimum number of calls required before calculating the failure rate.
              # Circuit Breaker will not open until at least 5 calls are recorded.
              minimumNumberOfCalls: 5

              # Number of test calls allowed when the Circuit Breaker moves
              # from OPEN to HALF_OPEN state.
              permittedNumberOfCallsInHalfOpenState: 3

              # Time the Circuit Breaker stays in OPEN state before transitioning
              # to HALF_OPEN and allowing test requests.
              waitDurationInOpenState: 10s

              # Failure percentage threshold.
              # If 50% or more of the monitored calls fail,
              # the Circuit Breaker transitions to OPEN state.
              failureRateThreshold: 50

              # Automatically transitions from OPEN to HALF_OPEN after
              # waitDurationInOpenState without requiring a new request.
              automaticTransitionFromOpenToHalfOpenEnabled: true

              # Uses a fixed number of calls (slidingWindowSize)
              # to calculate the failure rate.
              # Alternative: time_based (e.g., last 60 seconds).
              slidingWindowType: count_based
      ```
    - Code setup is:
      - Routing setup: 
        ```java
        package com.gomad.gateway;

        @Configuration
        public class RoutingConfig {

          @Bean
          public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
              return builder
                      .routes()
                      .route("producer", 
                        r -> 
                          r.path("/instance-info/**")
                          .filters(f -> f.circuitBreaker(config ->
                              config.setName("eComGatewayService").setFallbackUri("forward:/fallback/products")
                            ))
                          .uri("lb://PRODUCER"))
                          .build();
          }
        }
        ```
      - FallbackController.java is 
        ```java
        package com.gomad.gateway;

        import org.springframework.http.HttpStatus;
        import org.springframework.http.ResponseEntity;
        import org.springframework.web.bind.annotation.RequestMapping;
        import org.springframework.web.bind.annotation.RequestMethod;
        import org.springframework.web.bind.annotation.RestController;

        import java.util.Collections;
        import java.util.List;

        @RestController
        public class FallbackController {

            @RequestMapping(value = "/fallback/products", method = RequestMethod.GET)
            public ResponseEntity<List<String>> producerFallback(){
                return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                        .body(Collections.singletonList("Producer is not available from gateway."));
            }
        }
        ```
      - ```f.circuitBreaker(config -> config.setName("eComGatewayService").setFallbackUri("forward:/fallback/products"))``` in which:
        - name: eComGatewayService is configured in yaml file and **forward:/fallback/products** is FallbackController endpoint.
    
    - Testing: Here I have configured for producer and I stopped Producer instance and when I try to access producer from gateway like: **http://localhost:5000/instance-info** then output will be like:
      ```javascript
      [
        "Producer is not available from gateway."
      ]
      ```
      ![CircuitBreakerAtGatewayLevel](images/CircuitBreakerAtGatewayLevel.png)
- #### Retry Code setup:
  - When something is wrong, then it will retry for configured times.
  - ##### At Microservice Level:
    - Configuration level setup is:
      ```yaml
      resilience4j:
          retry:
            instances:
              ecomRetryBreaker:
                maxAttempts: 5
                waitDuration: 500ms
      ```
    - Code level setup is:
      ```java
      package com.gomad.consumer.rest_client;

      import io.github.resilience4j.retry.annotation.Retry;

      @Service
      @RequiredArgsConstructor
      public class ProviderRestClient {

          private final RestClient restClient;
          int attempt = 0;

          @Retry(name = "ecomRetryBreaker", fallbackMethod = "getInstanceInfoFallback")
          public String getInstanceInfo(){
              System.out.println("Tried for " + ++attempt);
              return restClient.get().uri("/instance-info")
                      .retrieve()
                      .body(String.class);
          }

          public String getInstanceInfoFallback(Throwable throwable){
              return "No instances available for PRODUCER";
          }
      }
      ```
    - Testing:
      ![RetryAtServiceLevelConsole](images/RetryAtServiceLevelConsole.png)
      ![RetryAtServiceLevelApiResponse](images/RetryAtServiceLevelApiResponse.png)
  - ##### At Gateway Level:
    - Configuration setup in yaml is:
      ```yaml
      resilience4j:
        retry:
          instances:
            ecomRetryBreaker:
              maxAttempts: 5
              waitDuration: 500ms
      ```
    - Code setup is:
      ```java
      package com.gomad.gateway;

      @Configuration
      public class RoutingConfig {

        @Bean
        public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
            return builder.routes()
            .route("consumer",
                r -> r
                    .path("/rest-client/**")
                    .filters(f ->
                        .rewritePath("/rest-client(?<segment>/?.*)", "/api/rest-client${segment}")

                        .retry(retryConfig -> retryConfig.setRetries(10).setMethods(HttpMethod.GET))
                    )
                    .uri("lb://CONSUMER")
              )
            .build();
        }
      }
      ```
    - Testing: 
      - Hitting **http://localhost:5000/rest-client** hits consumer which again access producer [which is not available]. So it will get error, so we will 
      ![RetryAtGatewayLevelConsole](images/RetryAtGatewayLevelConsole.png)
      ![RetryAtGatewayLevelApiResponse](images/RetryAtGatewayLevelApiResponse.png)
      - To get proper message then in consumer, we have to add GlobalExceptionHandler
        ```java
        package com.gomad.consumer.exceptions;

        import org.springframework.http.HttpStatus;
        import org.springframework.http.ResponseEntity;
        import org.springframework.web.bind.annotation.ExceptionHandler;
        import org.springframework.web.bind.annotation.RestControllerAdvice;

        @RestControllerAdvice
        public class GlobalExceptionHandler {

            @ExceptionHandler(IllegalStateException.class)
            public ResponseEntity<String> handleNoInstances(IllegalStateException ex) {
                return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                        .body(ex.getMessage());
            }
        }
        ```
        And in consumer application.yml:
        ```yaml
        server:
          error:
            include-message: always
        ```
        Now: 
        ![RetryAtGatewayLevelApiResponse2](images/RetryAtGatewayLevelApiResponse2.png)

- #### RateLimit Code setup:
  - ##### Apache Jmeter Setup
    - ###### Installation:
      - Before code setup, we need to setup Apache Jmeter:
        - Download Zip and extract of Apache Jmeter from [Apache Jmeter Download](https://jmeter.apache.org/download_jmeter.cgi)
        - Now click **apache-jmeter-5.6.3\bin\ApacheJMeter.jar** and it will open like 
          ![ApacheJmeterHomePage](images/ApacheJmeterHomePage.png)
  - ##### At Microservice Level:
    - Configuration setup is:
      ```yaml
      resilience4j:
        ratelimiter:
          instances:
            ecomRateLimiter:
              timeout-duration: 0
              limit-refresh-period: 4s
              limit-for-period: 2
      ```
    - Code setup is:
      ```java
      package com.gomad.consumer.controller;

      import io.github.resilience4j.ratelimiter.annotation.RateLimiter;

      @RestController
      @RequestMapping("/api/rest-client")
      @RequiredArgsConstructor
      public class RestClientController {

        @GetMapping("/names")
        @RateLimiter(name = "ecomRateLimiter", fallbackMethod = "rateLimiterRetryFallback")
        public ResponseEntity<String> getGreetingMessage(@RequestParam("name") String name){
            if(!name.equalsIgnoreCase("gomad")){
                throw new RuntimeException("Not allowed and tried for " + ++count + " times");
            }

            return new ResponseEntity<>(String.format("Hello Mr.%s", name), HttpStatus.OK);
        }

        public ResponseEntity<String> rateLimiterRetryFallback(@RequestParam("name") String name, Exception ex){
            return new ResponseEntity<>("Rate limit exceeded please wait.", HttpStatus.OK);
        }
      }
      ```
    - Testing using Apache Jmeter: 
      - Url is **http://localhost:8080/api/rest-client/names?name=gomad**
      - ###### Creating testplan and Testing:
      - [Test Plan] ➜ [Add] ➜ [Threads (User)] ➜ [Thread Group] then rename to RateLimitAtServiceLevelThreadGroup and keep No.of threads to 30 then it is like:
        ![RateLimitAtServiceLevelJmeterThreadGroup](images/RateLimitAtServiceLevelJmeterThreadGroup.png)
      - [RateLimitAtServiceLevelThreadGroup] ➜ [Add] ➜ [Sampler] ➜ [Http Request]
        ![RateLimitAtServiceLevelHttpRequest](images/RateLimitAtServiceLevelHttpRequest.png)
      - [RateLimitAtServiceLevelHttpRequest] ➜ [Add] ➜ [Listener] ➜ [View Results Tree] ➜ [RateLimitAtServiceLevelHttpRequestTestResults]
        ![RateLimitAtServiceLevelHttpRequestTestResultsSuccess](images/RateLimitAtServiceLevelHttpRequestTestResultsSuccess.png)
        ![RateLimitAtServiceLevelHttpRequestTestResultsExceedLimit](images/RateLimitAtServiceLevelHttpRequestTestResultsExceedLimit.png)
      - Report:
        - Since we have max limit to 2, and in jmeter it is 30, only 2 will be success and rest will get **"Rate limit exceeded please wait."**
  - ##### At Gateway Level:
    - In gateway, we need to configure redis for ratelimiting and dependency neede is **spring-boot-starter-data-redis-reactive**:
      ```xml
      <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-data-redis-reactive</artifactId>
      </dependency>
      ```
    - Docker Redis image command is:
      ```powershell
      docker run -d --name redis -p 6379:6379 redis
      ```
    - yaml config: No config
    - Code Config:
      ```java
      package com.gomad.gateway;

      import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
      import org.springframework.cloud.gateway.filter.ratelimit.RedisRateLimiter;

      @Configuration
      public class RoutingConfig {

          <!-- REDIS RATE LIMIT BEAN -->
          @Bean
          public RedisRateLimiter redisRateLimiter(){
              return new RedisRateLimiter(10, 20, 1);
          }

          <!-- REDIS RATE HOSTNAME KEY WISE RESOLVING BEAN, we can configure using users also -->
          @Bean
          public KeyResolver hostNameKeyResolver(){
              return exchange -> Mono.just(exchange.getRequest().getRemoteAddress().getHostName());
          }

          @Bean
          public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
              return builder.routes()
                .route("consumer",
                  r -> 
                    r
                      .path("/rest-client/**", "/api/feign/**", "/api/web-client/**", "/api/http-interface/**")
                      .filters(f ->
                        f
                          .rewritePath("/rest-client(?<segment>/?.*)", "/api/rest-client${segment}")

                          <!-- RATE LIMITER CONFIG -->
                          .requestRateLimiter(config -> 
                          config
                                .setRateLimiter(redisRateLimiter())
                                .setKeyResolver(hostNameKeyResolver())
                           )
                      )
                .uri("lb://CONSUMER")
              )
              .build();
          }
      }
      ```
    - In Consumer, for this I have created API:
      ```java
      package com.gomad.consumer.controller;

      @RestController
      @RequestMapping("/api/rest-client")
      @RequiredArgsConstructor
      public class RestClientController {
        @GetMapping("/rate-limiter")
        public ResponseEntity<String> getGreetingMessageForRateLimiter(){
            return new ResponseEntity<>(String.format("Hello Mr.%s", "govind Roshini"), HttpStatus.OK);
        }
      }
    - Testing:
      - API I have created for this in consumer is: **http://localhost:5000/rest-client/rate-limiter**
      - Make sure redis docker image is running else run ```docker run -d --name redis -p 6379:6379 redis```
      - ###### Creating testplan and Testing:
        - [Test Plan] ➜ [Add] ➜ [Threads (User)] ➜ [Thread Group] then rename to RateLimitAtGatewayLevelThreadGroup and keep No.of threads to 30 then it is like:
          ![RateLimitAtGatewayLevelThreadGroup](images/RateLimitAtGatewayLevelThreadGroup.png)

        - [RateLimitAtGatewayLevelThreadGroup] ➜ [Add] ➜ [Sampler] ➜ [Http Request]
          ![RateLimitAtGatewayLevelHTTPRequest](images/RateLimitAtGatewayLevelHTTPRequest.png)
          
        - [RateLimitAtGatewayLevelHTTPRequest] ➜ [Add] ➜ [Listener] ➜ [View Results Tree] ➜ [RateLimitAtGatewayLevelHTTPRequestResult]
          ![RateLimitAtGatewayLevelHTTPRequestResultSuccess](images/RateLimitAtGatewayLevelHTTPRequestResultSuccess.png)
          ![RateLimitAtGatewayLevelHttpRequestTestResultsExceedLimit](images/RateLimitAtGatewayLevelHttpRequestTestResultsExceedLimit.png)
        - Report:
          - Since we have max limit to 2, and in jmeter it is 30, only 2 will be success and rest will get **"Rate limit exceeded please wait."**
    - Docs for reference [redis-ratelimiter-code-setup](https://docs.spring.io/spring-cloud-gateway/reference/spring-cloud-gateway-server-webflux/gatewayfilter-factories/requestratelimiter-factory.html#redis-ratelimiter)

## Asynchronous Communication:
- Asynchronous communication allows tasks to run in the background without blocking the main thread. This improves application responsiveness and throughput, especially for time-consuming operations such as sending emails, calling external APIs, generating reports, or processing large files.
- #### Problem with Synchronous Communication:
  ![NormalCommunication](images/NormalCommunication.png)
  - ##### How it Works
    1. Order Service receives a request to place an order.
    2. Order Service calls Payment Service directly (REST API).
    3. Order Service waits for Payment Service to process the payment.
    4. After receiving the response, Order Service continues processing.
  - ##### Drawbacks
    - ###### 1. Tight Coupling
      - Order Service depends on Payment Service being available.
      - If Payment Service is down, Order Service cannot complete the request.

    - ###### 2. Increased Response Time
      - User must wait until Payment Service completes processing.
      - Slow downstream services increase overall latency.

    - ###### 3. Poor Scalability
      - As traffic increases, both services become bottlenecks.
      - Threads remain blocked while waiting for responses.

    - ###### 4. Single Point of Failure
      - Failure in Payment Service directly impacts Order Service.

---
- #### Asynchronous Communication:
  - ##### How it Works
    1. Order Service creates an order.
    2. Order Service publishes an event/message to a message broker.
    3. Message is stored safely in the queue/topic.
    4. Order Service immediately returns success response.
    5. Payment Service consumes the message whenever it is ready.
    6. Payment processing happens independently.
    ![AsynchronousCommunication](images/AsynchronousCommunication.png)
  - ##### Benefits of Asynchronous Communication:
    - ###### Better Performance:
      - Faster responses by avoiding waiting/blocking.
    - ###### Fault Tolerance	
      - System continues working despite service failures.
    - ###### Scalability:
      - Handles increasing load efficiently.
    - ###### Loose Coupling:
      - Services remain independent and less dependent on each other.
  - #### Message Exchanges
    - A **Message Exchange** is the process of transferring messages between a producer (sender) and a consumer (receiver) through a messaging system such as Kafka, RabbitMQ, or ActiveMQ.
    - Instead of communicating directly, services exchange messages via a broker, enabling asynchronous communication.
    - A message exchange acts as a communication bridge that transfers business events or data between services without creating tight dependencies.

    - ##### Purpose
      - Decouples sender and receiver.
      - Enables reliable message delivery.
      - Allows services to communicate independently.
      - Supports scalability and fault tolerance.

    - ##### Flow:
      ```Producer --> Message Broker --> Consumer```
    - ##### Example:
      - Here, the Order Service publishes a message, and the Payment Service consumes it later. The two services do not need to be active at the same time.
        ```text
        Order Service
            ↓ [OrderCreated Event]
          Kafka
            ↓
        Payment Service
        ```
  - #### Types of Messaging Exchanges:
    - Exchange:
      - Exchange is like a postman which receive all the messages from producers.
      - Now **Bindings** exists between Exchange and **Queue** and based on some logic, it will push messages into queues.
      - **Queues** are like buckets, where messages will be stored and there consumers will take messages.
      ![MessageExchange](images/MessageExchange.png)
    - ###### Types:
      - Based on binding techniques, exchanges are of following types:
        - Direct
        - Fanout
        - Topic
        - Headers
  - #### Direct Exchange:
    ![DirectExchange](images/DirectExchange.png)
  - #### Fanout Exchange
    ![FanoutExchange](images/FanoutExchange.png)
  - #### Topic Exchange
    ![TopicExchange](images/TopicExchange.png)
  - #### Headers Exchange
    ![HeadersExchange](images/HeadersExchange.png)
  - #### Exchanges Summary
    ![ExchangesSummary](images/ExchangesSummary.png)

### RabbitMQ Message Exchange:
- #### Local Setup And Springboot setup  
  - For local setup and springboot configuration of Rabbitmq, refer [here](#rabbitmq-setup)
  - RabbitMQ Management home page can be accessed at **http://localhost:15672** and username and password are **guest** and home page is like:
    ![RabbitMqManagementHomePage](images/RabbitMqManagementHomePage.png)
  - Extra configuration:
    ```yaml
    rabbitmq:
      exchange:
        name: consumer.exchange
      queue: 
        name: consumer.queue
      routing:
        key: consumer.tracking
    ```
  - 

## Apache Kafka
- Apache Kafka is an open source, distributed event streaming platform.
- Apache Kafka is a distributed event-streaming platform designed for high-throughput, fault-tolerant, real-time data processing.
- It stores events in topics, which are divided into partitions for scalability and parallel processing.
- Multiple consumers can independently read the same data using consumer groups, making Kafka ideal for microservices and event-driven architectures.
- Kafka retains messages for a configurable period, enabling replay, auditing, and event sourcing use cases.
- It is widely used for real-time analytics, log aggregation, data pipelines, stream processing, and inter-service communication.
- Kafka helps by
  - Decoupling services
  - Scalability
  - Replayability
  - Efficiency
- Flowchart:
  ```text
  [Producer] --> [Kafka] --> [Consumer(s)]
  ```
- There are different ways of passing data:
  | Method | Description | Example |
  |----------|-------------|---------|
  | Request/Response | One system calls another and waits for a reply | REST API, HTTP |
  | Batch Processing | System processes large chunks of data at intervals | Nightly data imports, reports |
  | Message Queues | One system sends a message to a queue, another pulls from it | RabbitMQ, SQS |
  | Event Streaming | Systems send and react to a constant flow of events | Kafka, Pulsar |

- Event streaming means continuously capturing events (data) in real-time, storing them in a log (like a timeline), and allowing systems to react to them either immediately or later.
- ### Kafka vs RabbitMQ
  | Feature | Kafka | RabbitMQ |
  |---------|-------|----------|
  | Model | Event streaming (log-based) | Message queuing |
  | Message storage | Keeps all messages for a set time (you can reread) | Deletes message after it's consumed |
  | Consumers | Each consumer group can read independently | Messages are removed once delivered |
  | Best for | High-throughput, real-time analytics, data replay | Task queueing, short-lived jobs |
  | Persistence | Designed for long-term storage and replay | Focused on short-term delivery |
  | Ordering | Guarantees order within a partition | No strict ordering unless manually handled |
  | Throughput | Very high (designed for streaming big data) | Moderate |

- ### Kafka Architecture & Components:
  ![KafkaBasicArchitecture](images/KafkaBasicArchitecture.png)
  ![KafkaTopicArchitecture](images/KafkaTopicArchitecture.png)
  ![KafkaPartitionArchitecture](images/KafkaPartitionArchitecture.png)
  ![KafkaOffsetArchitecture](images/KafkaOffsetArchitecture.png)
  ![KafkaClusterArchitecture](images/KafkaClusterArchitecture.png)
  ![KafkaCompleteArchitecture](images/KafkaCompleteArchitecture.png)

- ### Kafka Core Concepts (WhatsApp Analogy)
  | Term | Meaning in WhatsApp Analogy | Definition |
  |------|-----------------------------|------------|
  | Event | A message sent | A single unit of data or message that flows through Kafka. |
  | Producer | The sender of the message | An application or service that publishes events to Kafka topics. |
  | Consumer | The one who reads the message | An application or service that subscribes to Kafka topics to read messages. |
  | Topic | A group chat (e.g., "Orders", "Payments") | A category or feed name to which records are sent by producers. |
  | Partition | Sub-channels in a group for faster delivery | A topic can be split into partitions to enable parallel processing and scaling. |
  | Consumer Group | Team of people processing messages together | A group of consumers sharing the workload of reading from a topic. |
  | Offset | Bookmark of last message read | A position or marker in a partition that tracks how much a consumer has read. |
  | Broker | WhatsApp server storing and routing messages | A Kafka server that stores and serves Kafka messages. |
  | Zookeeper | Admin who keeps track of who’s doing what | Manages metadata, leader election, and configuration in Kafka (soon deprecated). |

- ### Kafka Advanced Concepts

  | Concept | Beginner Summary |
  |---------|------------------|
  | Retention | How long Kafka stores messages (like chat history) |
  | Replication | Kafka keeps copies of messages for safety |
  | Producer Acknowledgement | Ways to confirm if a message was successfully sent |
  | Dead Letter Queue (DLQ) | Special place to store failed messages |
  | Kafka Connect | Tool to connect Kafka with databases, cloud, etc. |
  | Kafka Streams | Allows you to process data inside Kafka in real-time |

- ### Zookeeper (Legacy Kafka Coordination Layer)
  - **Apache ZooKeeper** was traditionally used by Kafka to manage cluster metadata, broker registration, leader election, and configuration management.
  - Think of it as the cluster coordinator that kept track of which broker was responsible for which partition.
  - ZooKeeper became a bottleneck in very large Kafka deployments because it introduced an additional distributed system to maintain.
  - Kafka administrators had to monitor both Kafka brokers and ZooKeeper ensembles, increasing operational complexity.
  - Today, ZooKeeper is being phased out and is no longer required in modern Kafka deployments.
- ### Recent Development: KRaft Mode (ZooKeeper-Free Kafka)
  - Since Apache Kafka 2.8, Kafka introduced KRaft (Kafka Raft Metadata Mode) as a replacement for ZooKeeper.
  - Kafka 3.x versions have significantly matured KRaft, making it production-ready and the recommended architecture.
  - Benefits include simpler architecture, better scalability, faster failover, and reduced operational overhead.

- ### Installation 
  - Go through [Apache Kafka Quickstart](https://kafka.apache.org/quickstart/) for knowing more about apache kafka and it's installation.
  - #### Docker commands:
    - Zookeeper
      ```powershell
      docker run -d --name zookeeper -p 2181:2181 -e ZOOKEEPER_CLIENT_PORT=2181 -e ZOOKEEPER_TICK_TIME=2000 confluentinc/cp-zookeeper:7.5.0
      ```
    - Kafka
      ```powershell
      docker run -d --name kafka -p 9092:9092 -e KAFKA_BROKER_ID=1 -e KAFKA_ZOOKEEPER_CONNECT=zookeeper:2181 -e KAFKA_ADVERTISED_LISTENERS=PLAINTEXT://localhost:9092 -e KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR=1 --link zookeeper confluentinc/cp-kafka:7.5.0
      ```

- ### Recent Kafka Trends (2025–2026)
  - KRaft-first architecture is becoming the standard, eliminating ZooKeeper dependencies.
  - Kafka Streams and ksqlDB are increasingly used for real-time stream processing without external engines.
  - Cloud-managed services such as Confluent Cloud, Amazon MSK, Azure Event Hubs for Kafka, and Aiven Kafka are reducing operational burden.
  - Enterprises are adopting Kafka for event-driven microservices, CDC (Change Data Capture) using Debezium, and real-time AI/ML data pipelines.
  - Strong focus areas include exactly-once processing, schema governance (Schema Registry), and multi-region disaster recovery.

- ### Kakfa in CLI:
  - Once after Zookeeper and Kafka are installed, then
  - #### Login to Kafka Bash: 
    ```powershell
    docker exec -it kafka bash
    ```
    ![KafkaBash](images/KafkaBash.png)
    - It opens new terminal option like as shown in the image
  - #### kafka Topic creation:
    ```powershell
    kafka-topics --create --topic my-topic --bootstrap-server localhost:9092 --partitions 3 --replication-factor 1
    ```
    - It return like **Created topic my-topic.**
  - #### List topics:
    ```powershell
    kafka-topics --list --bootstrap-server localhost:9092
    ```
    - It return topics like:
      - my-topic
      - new-topic
  - #### Describe topics:
    ```powershell
    kafka-topics --describe --topic my-topic --bootstrap-server localhost:9092
    ```
    - It returns the details of that topic like 
      ```text
      Topic: my-topic TopicId: 6MdYFQIySe2hhWj3EISIVA PartitionCount: 3       ReplicationFactor: 1    Configs: 
        Topic: my-topic Partition: 0    Leader: 1       Replicas: 1     Isr: 1
        Topic: my-topic Partition: 1    Leader: 1       Replicas: 1     Isr: 1
        Topic: my-topic Partition: 2    Leader: 1       Replicas: 1     Isr: 1
      ```
  - #### Kafka Producer Client Tool:
    - It is to become like producer and creates streaming
    - Command is
      ```powershell
      kafka-console-producer --topic my-topic --bootstrap-server localhost:9092
      ```
  
  - #### Kafka Consumer Client Tool:
    - It is to become like consumer and creates streaming
    - Command is
      ```powershell
      kafka-console-consumer --topic my-topic --bootstrap-server localhost:9092 --from-beginning
      ```
    - Command with partition is:
      ```powershell
      kafka-console-consumer --topic my-topic --bootstrap-server localhost:9092 --from-beginning --property print.partition=true
      ```
  - #### Streaming of producer and consumer:
    ![StreamingOfProducerAndConsumer](images/StreamingOfProducerAndConsumer.png)
    - On left side, we have producer and consumer on right side. 
    - Streaming from producer will **automatically reflects** in consumer without refreshing.
  
  - #### Streaming of producer and consumer with grouping:
    ```powershell
    kafka-console-consumer --topic my-topic --bootstrap-server localhost:9092 --from-beginning --group my-group
    ```
    ![StreamingOfProducerAndConsumerGroup](images/StreamingOfProducerAndConsumerGroup.png)
    - created 2 consumers and both can see the messages sent from producer.
  - #### Streaming of producer and consumer with grouping and partioning from producer:
    ```powershell
    kafka-console-producer --topic my-topic --bootstrap-server localhost:9092 --property "parse.key=true" --property "key.separator=:"
    ```
    - Now producer will send messages like:
      ```text
      user1: hi
      user2: hello
      user3: all good ?
      user4: yes
      user5: hurrah
      user1: yeah
      user1: from user1
      user2: from user2
      user3: from user3
      user1: user1 is good
      ```
      - here ":" is delimitor and user* will create partitions and each consumer will listen to each partition always and there won't be any mixing again like in below image, consumer-1 is always listening to user2 and user3 and consumer-2 is listening to user1.
    - with above one, there won't be any partition and all messages will go to one group only
    ![StreamingOfProducerAndConsumerGroupPartitioning](images/StreamingOfProducerAndConsumerGroupPartitioning.png)
    - We can get the stats of messages also like
      ```powershell
      kafka-consumer-groups --bootstrap-server localhost:9092 --describe --group my-group
      ```
      ![StreamingOfProducerAndConsumerGroupPartitioningDescription](images/StreamingOfProducerAndConsumerGroupPartitioningDescription.png)
    - Here lag means consumer is not available and messages yet to read.

- ### Kafka in Springboot
  - #### Producer:
    - Dependency needed is:
      - kafka
        ```xml
        <dependency>
          <groupId>org.springframework.boot</groupId>
          <artifactId>spring-boot-starter-kafka</artifactId>
        </dependency>
        ```
    - Configuration:
      ```yaml
      spring:
        kafka:
          producer:
            bootstrap-servers: localhost:9092
      ```
    - Code:
      ```java
      package com.gomad.kafkaproducer.controller;

      import org.springframework.kafka.core.KafkaTemplate;

      @RestController 
      @RequestMapping("/api/producer")
      public class KafkaProducer {

          private final KafkaTemplate<String, String> kafkaTemplate;

          public KafkaProducer(KafkaTemplate<String, String> kafkaTemplate){
              this.kafkaTemplate = kafkaTemplate;
          }

          @PostMapping("/send")
          public String sendMessage(@RequestParam String message){
              kafkaTemplate.send("new-topic", message);
              return String.format("Message sent is %s", message);
          }
      }
      ```
    - Here I have created to send producer messages to "new-topic". 
    - In cmd on left side I am making curl like 
      ```cmd
      curl -X POST -G "http://localhost:8080/api/producer/send" --data-urlencode "message=this is from command line terminal"
      ```
    - On right side, I logged as new-topic consumer and data is coming like
    ![KafkaProducerFromSpringboot](images/KafkaProducerFromSpringboot.png)

  - #### Consumer:
    - Dependency needed is:
      - kafka
        ```xml
        <dependency>
          <groupId>org.springframework.boot</groupId>
          <artifactId>spring-boot-starter-kafka</artifactId>
        </dependency>
        ```
    - Configuration:
      ```yaml
      spring:
        kafka:
          consumer:
            bootstrap-servers: localhost:9092
      ```
    - Code:
      ```java
      package com.gomad.kafkaconsumer.services;

      import org.springframework.kafka.annotation.KafkaListener;

      @Component 
      public class KafkaConsumer {

          @KafkaListener(topics = "new-topic", groupId = "my-group")
          public void listen(String message){
              System.out.println("Message from topic is " + message);
          }
      }
      ```
    - Now on sending message from producer, we will currently consoling it like as in below image.

      ![KafkaProducerConsumerFromSpringboot](images/KafkaProducerConsumerFromSpringboot.png)
  
  - #### Topic Creation:
    - If we refer to any topic which is not there, then a new topic will be created.
      ```java

      <!-- Referring Existing Topic "new-topic" -->
      @PostMapping("/send")
      public String sendMessage(@RequestParam String message){
          kafkaTemplate.send("new-topic", message);
          return String.format("Message sent is %s", message);

      }

      <!-- Referring New topic "new-topic-2" which is not there -->
      @GetMapping("/send-2")
      public String sendMessage2(@RequestParam String message){
          kafkaTemplate.send("new-topic-2", message);
          return String.format("Message sent is %s", message);
      }
      ```
      ![KafkaNewTopicCreationOnReferring](images/KafkaNewTopicCreationOnReferring.png)
    - Without admin rights, just by creating bean, we can create new topic like:
      ```java
      package com.gomad.kafkaproducer.config;

      import org.apache.kafka.clients.admin.NewTopic;
      import org.springframework.context.annotation.Bean;
      import org.springframework.context.annotation.Configuration;

      @Configuration
      public class KafkaTopicConfig {

          @Bean
          public NewTopic newTopic(){
              return new NewTopic("new-topic-api", 3, (short) 1);
          }
      }
      ```
    - When we want to create a topic without creating a bean, then we need to do it with admin rights and the code is like:
      ```java
      package com.gomad.kafkaproducer.controller;

      @RestController 
      @RequestMapping("/api/producer")
      public class KafkaProducer {

        @Value("${spring.kafka.producer.bootstrap-servers}")
        private String bootstrapServers;

        public boolean createNewTopic(
                String topic,
                int partitionCount,
                int replicationCount) {

            Map<String, Object> config = Map.of(
                    AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG,
                    bootstrapServers
            );

            try (AdminClient adminClient = AdminClient.create(config)) {

                NewTopic newTopic = new NewTopic(
                        topic,
                        partitionCount,
                        (short) replicationCount
                );

                adminClient.createTopics(
                        java.util.Collections.singleton(newTopic)
                ).all().get();

                return true;

            } catch (Exception e) {
                e.printStackTrace();
                return false;
            }
        }


        @GetMapping("/create-topic")
        public String createTopic(@RequestParam String topic,@RequestParam int partitionCount,@RequestParam int replicationCount){
            boolean status = createNewTopic(topic, partitionCount, replicationCount);
            return status ? "Created topic" : "Error in topic creation";
        }
      }
      ```
    - Note:
      - With bean type, topic will be created automatically
      - API type i.e without bean, ```http://localhost:8080/api/producer/create-topic?topic=new-topic-api-chrome&partitionCount=3&replicationCount=1``` is the api to create a new topic.
      - ```text
        [appuser@f96fa5f179b1 ~]$ kafka-topics --list --bootstrap-server localhost:9092
        __consumer_offsets
        my-topic
        new-topic
        new-topic-2 ------------------------------------> created on reference
        new-topic-api ----------------------------------> created by bean
        new-topic-api-chrome ---------------------------> created by api
        [appuser@f96fa5f179b1 ~]$
        ```
    - #### Serialization & Deserialization of Kafka objects:
      - In above examples, we are just sending strings but in real world, we will have java objects like RiderLocation:
        ```java
        <!-- Consumer Level -->
        package com.gomad.kafkaconsumer.models;

        <!-- Producer Level -->
        package com.gomad.kafkaproducer.models;

        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        public class RiderLocation {

            private String riderId;
            private double latitude;
            private double longitude;
        }
        ```
      - In such scenarios we need to configure for 
        - **serialization** in producer level like:
          ```yaml
          spring:
            application:
              name: kafkaproducer
            kafka:
              producer:
                bootstrap-servers: localhost:9092
                key-serializer: org.apache.kafka.common.serialization.StringSerializer
                value-serializer: org.springframework.kafka.support.serializer.JacksonJsonSerializer
                properties:
                  spring.json.add.type.headers: false
          ```
        - **de-serialization** in consumer level like:
          ```yaml
          spring:
            application:
              name: kafkaconsumer
            kafka:
              consumer:
                bootstrap-servers: localhost:9092
                key-deserializer: org.apache.kafka.common.serialization.StringDeserializer
                value-deserializer: org.springframework.kafka.support.serializer.ErrorHandlingDeserializer
                properties:
                  spring.deserializer.value.delegate.class: org.springframework.kafka.support.serializer.JacksonJsonDeserializer
                  spring.json.trusted.packages: "*"
                  spring.json.value.default.type: com.gomad.kafkaconsumer.models.RiderLocation
          ```
      
      - Now in producer, we need to modify existing kafkaTemplate or create a new kafkatemplate:
        ```java
        package com.gomad.kafkaproducer.controller;

        import com.gomad.kafkaproducer.models.RiderLocation;
        import lombok.RequiredArgsConstructor;
        import org.springframework.kafka.core.KafkaTemplate;
        import org.springframework.web.bind.annotation.PostMapping;
        import org.springframework.web.bind.annotation.RequestMapping;
        import org.springframework.web.bind.annotation.RequestParam;
        import org.springframework.web.bind.annotation.RestController;

        @RestController
        @RequestMapping("/api/rider/producer")
        @RequiredArgsConstructor
        public class KafkaRiderProducer {

            private final KafkaTemplate<String, RiderLocation> kafkaTemplate;

            @PostMapping("/send")
            public String sendMessage(@RequestBody RiderLocation location){
                kafkaTemplate.send("riders", location);
                return String.format("Message sent is %s", location.getRiderId());
            }
        }
        ```
        - It will create a new topic **riders** and kafkaTemplate is using **RiderLocation**.
      - Now in consumer, we will create normal listener like:
        ```java
        package com.gomad.kafkaconsumer.services;

        import com.gomad.kafkaconsumer.models.RiderLocation;
        import org.springframework.kafka.annotation.KafkaListener;
        import org.springframework.stereotype.Component;

        @Component 
        public class KafkaConsumer {

            @KafkaListener(topics = "riders", groupId = "my-group")
            public void listen2(RiderLocation location){
                System.out.println("Rider message is " + location.toString());
            }

        }
        ```
      - Testing: 
        - Producer sending rider location
        ![KafkaRiderLocationSending](images/KafkaRiderLocationSending.png)
        - Kafka Consumer Console level log:
        ![KafkaConsumerConsoleLevelRiderLog](images/KafkaConsumerConsoleLevelRiderLog.png)
        ![KafkaBashLevelRiderLog](images/KafkaBashLevelRiderLog.png)
        
- ### Cloud functions:
  - #### Functional Interfaces:
    ```java
    import java.util.function.Consumer;
    import java.util.function.Function;
    import java.util.function.Predicate;
    import java.util.function.Supplier;

    public class JavaFunction {
        public static void main(String[] args) {
            
            Function<String, Integer> getLength = word -> word.length();

            System.out.println(getLength.apply("govind")); // 6

            Consumer<String> print = word -> System.out.println(word);
            print.accept("this is govind printed from consumer"); // this is govind printed from consumer

            Supplier<String> create = () -> "This is created from supplier";
            System.out.println(create.get()); // This is created from supplier

            Predicate<Integer> isMajor = age -> age >= 18;
            System.out.println(isMajor.test(20)); // true
        }
    }
    ```

  - #### Spring cloud functions:
    - Dependencies needed are:
      ```xml
      <dependency>
        <groupId>org.springframework.cloud</groupId>
        <artifactId>spring-cloud-function-web</artifactId>
      </dependency>
      <dependency>
        <groupId>org.springframework.cloud</groupId>
        <artifactId>spring-cloud-starter-function-web</artifactId>
      </dependency>
      ```
    - Here I want to uppercase the letters using rest api, for this, we don't need to follow conventional procedures instead we can use functional interfaces and using yaml, we can configure the endpoint and all.
    - Java code setup:
      ```java
      package com.gomad.spring_cloud_function;

      import org.springframework.context.annotation.Bean;
      import org.springframework.context.annotation.Configuration;

      import java.util.function.Function;

      @Configuration
      public class FunctionsClass {

          @Bean
          public Function<String, String> upperCase(){
              return String::toUpperCase;
          }
      }
      ```
    - Configuration setup:
      ```yaml
      spring:
        application:
          name: spring_cloud_function
        cloud:
          function:
            definition: uppercase
            web:
              path: /uppercase
      ```
    - Testing:
      ![SpringCloudFunctionForUppercase](images/SpringCloudFunctionForUppercase.png)
  
  - #### Spring Cloud Stream:
    - Lets you write plain java functions and then "bind" them to messaging destinations (topics, queues) without writing any broker-specific code.
    - Architecture is like:
      ```text
      +--------------+       +--------------+    +----------> [RabbitMQ]
      |              |       |              |    |
      |  Spring boot | ----> | Spring Cloud | ---|
      |     App      |       |    Stream    |    |
      +--------------+       +--------------+    +----------> [Kafka]
      ```
    - Means same code will be there, but in pom.xml, we will change the dependencies and small configuration and rest will be taken care by **spring cloud stream**
  - #### Streams for Kafka:
    - Dependencies needed are: [Same for both producer and consumer]
      ```xml
      <!-- Springboot Starter -->
      <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter</artifactId>
      </dependency>

      <!-- Stream  -->
      <dependency>
        <groupId>org.springframework.cloud</groupId>
        <artifactId>spring-cloud-stream</artifactId>
      </dependency>

      <!-- kafka stream and here we can change this to rabbitmq -->
      <dependency>
        <groupId>org.springframework.cloud</groupId>
        <artifactId>spring-cloud-stream-binder-kafka</artifactId>
      </dependency>

      <!-- Object serialization -->
      <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-jackson</artifactId>
      </dependency>

      <!-- Lombok for getters & setters -->
      <dependency>
        <groupId>org.projectlombok</groupId>
        <artifactId>lombok</artifactId>
        <optional>true</optional>
      </dependency>
      ```
    - Producer end:
      ```java
      package com.gomad.kafkaproducer.controller;

      import com.gomad.kafkaproducer.models.RiderLocation;
      import lombok.extern.slf4j.Slf4j;
      import org.springframework.context.annotation.Bean;
      import org.springframework.stereotype.Component;

      import java.util.function.Supplier;

      @Component
      @Slf4j
      public class KafkaRiderProducerStream {

          @Bean
          public Supplier<RiderLocation> sendRiderLocation(){
              return () -> {
                  RiderLocation location = new RiderLocation("rider123", 34.56, 145.67);
                  log.info("Sending location for {}", location.getRiderId());
                  return location;
              };
          }
      }
      ```
      ---
      ```yaml
        spring:
          cloud:
            function:
              definition: sendRiderLocation

            stream:
              bindings:
                sendRiderLocation-out-0:
                  destination: riders-stream
                  content-type: application/json
                  producer:
                    poller:
                      fixed-delay: 5000

              kafka:
                binder:
                  brokers: localhost:9092
      ```
      - **sendRiderLocation** used in yaml file should be as same as in java method.
    
    - Consumer end:
      ```java
      package com.gomad.kafkaconsumer.services;

      import com.gomad.kafkaconsumer.models.RiderLocation;
      import lombok.extern.slf4j.Slf4j;
      import org.springframework.context.annotation.Bean;
      import org.springframework.context.annotation.Configuration;

      import java.util.function.Consumer;

      @Configuration
      @Slf4j
      public class KafkaRiderConsumerStream {

          @Bean
          public Consumer<RiderLocation> riderLocationConsumer(){
              return location -> log.info("RiderLocation: {}", location.toString());
          }
      }
      ```
      ---
      ```yaml
      spring:
        cloud:
          function:
            definition: riderLocationConsumer

          stream:
            bindings:
              riderLocationConsumer-in-0:
                destination: riders-stream
                content-type: application/json
                group: rider-consumer-group

            kafka:
              binder:
                brokers: localhost:9092
      ```
      - **riderLocationConsumer** used in yaml file should be as same as in java method.
  - #### Testing kafka streams:
    ![StreamskafkaProducerConsumerConsole](images/StreamskafkaProducerConsumerConsole.png)
    - In producer side [left side], "Sending location for rider123" is logging for every 5 seconds from "Supplier".
    - In consumer side [right side], "RiderLocation: RiderLocation(riderId=rider123, latitude=34.56, longitude=145.67)" is logging for every 5 seconds from "Consumer"
  - #### Adding partitions:
    - In general, when there are multiple users, then we can see partitions. Here using java **Random** I am creating multiple users with multiple data, now on kafka bash, we can see the difference. For this I have created **riders-partition** topic with 3 partitions.
      ```java
      @Component
      @Slf4j
      public class KafkaRiderProducerStream {

          @Bean
          public Supplier<RiderLocation> sendRiderLocation(){
              Random random = new Random();
              return () -> {
                  double latitude = -90 + (180 * random.nextDouble());
                  double longitude = -180 + (360 * random.nextDouble());
                  String riderId = "rider-" + random.nextInt(50);

                  RiderLocation location = new RiderLocation(riderId, latitude, longitude);
                  log.info("Sending location for {}", location.getRiderId());
                  return location;
              };
          }
      }
      ```
    - ##### Testing
      ![RiderParitionProducer](images/RiderParitionProducer.png)
      ![RiderParitionConsumer](images/RiderParitionConsumer.png)
      ![RiderParitionKafkaBash](images/RiderParitionKafkaBash.png)
  
  - #### Adding different topics:
    - In producer, we will add one more kafka producer topic and configure them like:
      ```java
      @Component
      @Slf4j
      public class KafkaRiderProducerStream {

        @Bean
        public Supplier<RiderLocation> sendRiderLocation(){
          <!-- Already this topic is there -->
        }

        <!-- Extra topic is added -->
        @Bean
        public Supplier<Message<String>> sendRiderStatus(){
            Random random = new Random();
            return () -> {
                String riderId = "rider-" + random.nextInt(50);
                String status = random.nextBoolean() ? "ride started": "ride completed";

                log.info("Status for {} is {}", riderId, status);
                return MessageBuilder.withPayload(riderId + ":" + status)
                        .setHeader(KafkaHeaders.KEY, riderId.getBytes())
                        .setHeader(MessageHeaders.CONTENT_TYPE, MimeTypeUtils.TEXT_PLAIN)
                        .build();
            };
        }
      }
      ```
      ---
      ```yaml
      spring:
        cloud:
          function:
            definition: sendRiderLocation;sendRiderStatus
          stream:
            bindings:
              <!-- Already this topic is there -->
              sendRiderLocation-out-0:
                destination: riders-partition
                content-type: application/json
                producer:
                  poller:
                    fixed-delay: 2000
              <!-- Extra topic is added -->
              sendRiderStatus-out-0:
                destination: riders-status
                content-type: application/json
                producer:
                  poller:
                    fixed-delay: 2000

            kafka:
              binder:
                brokers: localhost:9092      
      ```
      - In definition, add new function name **sendRiderStatus**

    - In consumer, we can do this by:
      ```java
      @Configuration
      @Slf4j
      public class KafkaRiderConsumerStream {

        <!-- Already this topic is there -->
        @Bean
        public Consumer<RiderLocation> riderLocationConsumer(){
            return location -> log.info("RiderLocation: {}", location.toString());
        }

        <!-- Extra topic is added -->
        @Bean
        public Consumer<String> riderStatusConsumer(){
            return status -> log.info("Status- {}", status);
        }
      }
      ```
      ---
      ```yaml
      spring:
        cloud:
          function:
            definition: sendRiderLocation;sendRiderStatus

          stream:
            bindings:
              <!-- Already this topic is there -->
              sendRiderLocation-out-0:
                destination: riders-partition
                content-type: application/json
                producer:
                  poller:
                    fixed-delay: 2000
              <!-- Extra topic is added -->
              sendRiderStatus-out-0:
                destination: riders-status
                content-type: application/json
                producer:
                  poller:
                    fixed-delay: 2000

            kafka:
              binder:
                brokers: localhost:9092
      ```
      - In definition, add new function name **sendRiderStatus**

    - ##### Testing different topics:
      ![KafkaProducerDifferentTopics](images/KafkaProducerDifferentTopics.png)
      ![KafkaConsumerDifferentTopics](images/KafkaConsumerDifferentTopics.png)
      ![KafkaBashDifferentTopics](images/KafkaBashDifferentTopics.png)
      
  - #### Adding Consumer groups:
    - Already in our consumer configuration, we're adding group like:
      ```yaml
      spring:
        cloud:
          function:
            definition: riderLocationConsumer;riderStatusConsumer

          stream:
            bindings:
              riderLocationConsumer-in-0:
                destination: riders-partition
                content-type: application/json
                group: rider-consumer-group      # grouping
              riderStatusConsumer-in-0:
                destination: riders-status
                content-type: application/json
                group: rider-status-group        # grouping

            kafka:
              binder:
                brokers: localhost:9092
      ```
      - Now I have created 2 instances of consumer which is running on 8081 and 8082 and it automatically allows each instance to listen to one topic
  - #### Testing consumer groups:
    - When single instance is there, consumer will be like:
      - - It is listening to both status and rider location
      ![KafkaConsumerDifferentTopics](images/KafkaConsumerDifferentTopics.png)
    - Now I have created 2 consumer instances and now:
      - It is listening to rider status
      ![KafkaConsumerDifferentGroup1](images/KafkaConsumerDifferentGroup1.png)
      - It is listening to rider location
      ![KafkaConsumerDifferentGroup2](images/KafkaConsumerDifferentGroup2.png)

## Default RabbitMq -> Spring cloud rabbitmq streams ->  Spring cloud Kafka streams
- ### Default RabbitMq:
  - Dependencies needed for both Producer and Consumer:
    ```xml
    <properties>
      <java.version>17</java.version>
      <spring-cloud.version>2026.0.0</spring-cloud.version>
    </properties>

    <dependencies>
      <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-actuator</artifactId>
      </dependency>
      <dependency>
        <groupId>org.springframework.cloud</groupId>
        <artifactId>spring-cloud-starter-bus-amqp</artifactId>
      </dependency>
    </dependencies>

    <dependencyManagement>
      <dependencies>
        <dependency>
          <groupId>org.springframework.cloud</groupId>
          <artifactId>spring-cloud-dependencies</artifactId>
          <version>${spring-cloud.version}</version>
          <type>pom</type>
          <scope>import</scope>
        </dependency>
      </dependencies>
    </dependencyManagement>
    ```
  - Yaml configurations for both producer and consumer are same and is:
    ```yaml
    <!-- Same configuration for Producer & Consumer -->
    spring:
      rabbitmq:
        host: localhost
        port: 5672
        username: guest
        password: guest

    management:
      endpoints:
        web:
          exposure:
            include: "*" # to include /busrefresh

    rabbitmq:
      exchange:
        name: producer.exchange
      queue:
        name: producer.queue
      routing:
        key: producer.tracking
    ```
  - Default RabbitMQ Configuration is same for producer and consumer and is:
    ```java
    // Import RabbitMQ core classes such as Queue, Exchange, Binding,
    // QueueBuilder, ExchangeBuilder and BindingBuilder.
    import org.springframework.amqp.core.*;

    // Provides the connection between Spring Boot and RabbitMQ.
    import org.springframework.amqp.rabbit.connection.ConnectionFactory;

    // Used to declare RabbitMQ queues, exchanges and bindings automatically.
    import org.springframework.amqp.rabbit.core.RabbitAdmin;

    // Used to send messages from the Spring Boot application to RabbitMQ.
    import org.springframework.amqp.rabbit.core.RabbitTemplate;

    // Converts Java objects into JSON messages and vice versa.
    import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
    import org.springframework.amqp.support.converter.MessageConverter;

    // Injects values from application.properties or application.yml.
    import org.springframework.beans.factory.annotation.Value;

    // Marks this class as a Spring configuration class.
    // Spring scans this class and registers its @Bean methods in the application context.
    import org.springframework.context.annotation.Bean;
    import org.springframework.context.annotation.Configuration;

    @Configuration
    public class DefaultRabbitMQConfiguration {

        // Reads the queue name from application.properties / application.yml.
        // Example: rabbitmq.queue.name=consumer-queue
        @Value("${rabbitmq.queue.name}")
        private String queueName;

        // Reads the exchange name from application.properties / application.yml.
        // Example: rabbitmq.exchange.name=consumer-exchange
        @Value("${rabbitmq.exchange.name}")
        private String exchangeName;

        // Reads the routing key used to route messages from exchange to queue.
        // Example: rabbitmq.routing.name=consumer.routing.key
        @Value("${rabbitmq.routing.key}")
        private String routingKey;


        // Creates and registers a RabbitMQ queue as a Spring Bean.
        @Bean
        public Queue queue() {

            return QueueBuilder
                    // Creates a durable queue.
                    // Durable queues survive RabbitMQ broker restarts.
                    .durable(queueName)

                    // Builds and returns the Queue definition.
                    .build();
        }


        // Creates and registers a Topic Exchange as a Spring Bean.
        @Bean
        public TopicExchange exchange() {

            return ExchangeBuilder

                    // Creates a topic exchange with the configured name.
                    // Topic exchanges route messages using routing key patterns.
                    // Example patterns: order.*, order.#, user.created
                    .topicExchange(exchangeName)

                    // Makes the exchange durable.
                    // The exchange survives RabbitMQ broker restarts.
                    .durable(true)

                    // Builds and returns the TopicExchange definition.
                    .build();
        }


        // Connects the queue to the exchange using the configured routing key.
        @Bean
        public Binding binding() {

            return BindingBuilder

                    // Specifies the queue that should receive messages.
                    .bind(queue())

                    // Specifies the exchange to which the queue is connected.
                    .to(exchange())

                    // Defines the routing key used for message routing.
                    // The routing key must match for the message to reach this queue.
                    .with(routingKey);
        }


        // Creates RabbitAdmin to manage RabbitMQ resources programmatically.
        // It can declare queues, exchanges and bindings on the RabbitMQ broker.
        @Bean
        public AmqpAdmin amqpAdmin(ConnectionFactory connectionFactory) {

            // Creates RabbitAdmin using the application's RabbitMQ connection.
            RabbitAdmin admin = new RabbitAdmin(connectionFactory);

            // Enables automatic declaration of RabbitMQ resources
            // when the application starts and a connection is established.
            admin.setAutoStartup(true);

            // Returns RabbitAdmin as an AmqpAdmin Spring Bean.
            return admin;
        }


        // Creates a JSON message converter.
        // It converts Java objects into JSON before sending them to RabbitMQ.
        // It also converts incoming JSON messages back into Java objects
        // when the receiving listener is configured with compatible types.
        @Bean
        public MessageConverter messageConverter() {

            return new JacksonJsonMessageConverter();
        }


        // Creates and configures RabbitTemplate.
        // RabbitTemplate is the main Spring AMQP component used
        // to publish/send messages to RabbitMQ.
        @Bean
        public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {

            // Creates RabbitTemplate using the RabbitMQ connection factory.
            RabbitTemplate template = new RabbitTemplate(connectionFactory);

            // Configures JSON conversion for messages sent and received
            // through this RabbitTemplate.
            template.setMessageConverter(messageConverter());

            // Sets the default exchange for message publishing.
            // Messages sent without explicitly specifying an exchange
            // will use this configured exchange.
            template.setExchange(exchangeName);

            // Returns the configured RabbitTemplate Spring Bean.
            return template;
        }

    }
    ```
  - Producer of RabbitMQ:
    ```java
    package com.gomad.producer;

    import lombok.RequiredArgsConstructor;
    import org.springframework.amqp.rabbit.core.RabbitTemplate;
    import org.springframework.beans.factory.annotation.Value;
    import org.springframework.web.bind.annotation.GetMapping;
    import org.springframework.web.bind.annotation.RequestMapping;
    import org.springframework.web.bind.annotation.RestController;

    import java.util.Map;

    @RestController
    @RequiredArgsConstructor
    @RequestMapping("/api/rabbitmq")
    public class DefaultRabbitMqProducer {

        @Value("${server.port}")
        private String port;

        private final String instanceId = java.util.UUID.randomUUID().toString();

        private final RabbitTemplate rabbitTemplate;

        @Value("${rabbitmq.exchange.name}")
        private String exchangeName;

        @Value("${rabbitmq.routing.key}")
        private String routingKey;

        @GetMapping("/default")
        public String getInstanceInfo(){
            System.out.printf("Request received at instance running on port: %s\n", port);
            rabbitTemplate.convertAndSend(exchangeName, routingKey, Map.of("id", instanceId, "status", "true"));
            return String.format("Instance served by PORT: %s. Instance ID: %s", port, instanceId);
        }
    }
    ```
  - Consumer of RabbitMQ:
    ```java
    package com.gomad.consumer;

    import org.springframework.amqp.rabbit.annotation.RabbitListener;
    import org.springframework.stereotype.Service;

    import java.util.Map;

    @Service
    public class DefaultRabbitMqConsumer {

        @RabbitListener(queues = "${rabbitmq.queue.name}")
        public void handleProducerEvent(Map<String, Object> event){
            System.out.println("Producer queue message is " + event);
        }
    }
    ```
  - Testing:
    - Producer: **http://localhost:8080/api/rabbitmq/default**
    ![DefaultRabbitMQProducer](images/DefaultRabbitMQProducer.png)
    - RabbitMQManager with 1 producer waiting:
    ![DefaultRabbitMQManagerBeforeConsuming](images/DefaultRabbitMQManagerBeforeConsuming.png)
    - Launch consumer and check console:
    ![DefaultRabbitMQConsumer](images/DefaultRabbitMQConsumer.png)
    - RabbitMQManager with 0 producer waiting as it is consumed by Consumer:
    ![DefaultRabbitMQManagerAfterConsuming](images/DefaultRabbitMQManagerAfterConsuming.png)

- ### Spring cloud stream RabbitMQ:
  - Dependencies needed in both producer and consumer are:
    ```xml
    <!--	Stream RabbitMQ Dependency	-->
		<dependency>
			<groupId>org.springframework.cloud</groupId>
			<artifactId>spring-cloud-stream</artifactId>
		</dependency>
		<dependency>
			<groupId>org.springframework.cloud</groupId>
			<artifactId>spring-cloud-stream-binder-rabbit</artifactId>
		</dependency>
		<dependency>
			<groupId>org.springframework.boot</groupId>
			<artifactId>spring-boot-starter-jackson</artifactId>
		</dependency>
		<!--	Stream RabbitMQ Dependency	-->
    ```
  - Now in producer, we created **StreamRabbitMqProducer**:
    ```java
    package com.gomad.producer;

    import lombok.RequiredArgsConstructor;
    import org.springframework.amqp.rabbit.core.RabbitTemplate;
    import org.springframework.beans.factory.annotation.Value;
    import org.springframework.cloud.stream.function.StreamBridge;
    import org.springframework.web.bind.annotation.GetMapping;
    import org.springframework.web.bind.annotation.RequestMapping;
    import org.springframework.web.bind.annotation.RestController;

    import java.util.Map;

    @RestController
    @RequiredArgsConstructor
    @RequestMapping("/api/rabbitmq")
    public class StreamRabbitMqProducer {

        @Value("${server.port}")
        private String port;

        private final String instanceId = java.util.UUID.randomUUID().toString();

        // Here bridge can be used to create message on some event, we can use supplier also but it is like continuous streaming.
        private final StreamBridge streamBridge;

        // private final RabbitTemplate rabbitTemplate;
        // @Value("${rabbitmq.exchange.name}")
        // private String exchangeName;
        // @Value("${rabbitmq.routing.key}")
        // private String routingKey;

        @GetMapping("/stream")
        public String getInstanceInfo(){
            System.out.printf("Request received at instance running on port: %s\n", port);
            // rabbitTemplate.convertAndSend(exchangeName, routingKey, Map.of("id", instanceId, "status", "true"));
            streamBridge.send("getInstanceInfo-out-0", Map.of("id", instanceId, "status", "true"));
            return String.format("Instance served by PORT: %s. Instance ID: %s", port, instanceId);
        }
    }
    ```
  - In producer, configuration is: 
    ```yaml
    spring:
      application:
        name: producer

      cloud:
        stream:
          bindings:
            getInstanceInfo-out-0:   # it is as same as method where streamBridge is used.
              destination: producer.exchange
              content-type: application/json

          rabbit:
            bindings:
              getInstanceInfo-out-0:
                producer:
                  routing-key-expression: "'producer.tracking'"
    ```
  - Producer Testing:
    - Stream RabbitMQ Producer on **http://localhost:8080/api/rabbitmq/stream**
    ![StreamRabbitMQProducer](images/StreamRabbitMQProducer.png)
    - Old consumer, in which still stream didn't get configured, is consuming updated producer.
    ![DefaultRabbitMQConsumerBeforeStream](images/DefaultRabbitMQConsumerBeforeStream.png)
  
  - In Consumer, we have removed that **DefaultRabbitMQConfiguration** and created **StreamRabbitMqConsumer**:
    ```java
    package com.gomad.consumer;
    import org.springframework.context.annotation.Bean;
    import org.springframework.stereotype.Service;

    import java.util.Map;
    import java.util.function.Consumer;

    @Service
    public class StreamRabbitMqConsumer {

    //    @RabbitListener(queues = "${rabbitmq.queue.name}")
    //    public void handleProducerEvent(Map<String, Object> event){
    //        System.out.println("Producer queue message is " + event);
    //    }

        @Bean
        public Consumer<Map<String, Object>> handleProducerEvent(){
            return event -> {
                System.out.println("Producer stream queue message from consumer is " + event);
            };
        }
    }
    ```
  - In Consumer, configuration setup is:
    ```yaml
    spring:
      application:
        name: producer

      cloud:
        function:
          definition: handleProducerEvent # cloud.function.definition is used since it has Consumer which is from Utils but not from Cloud.
        stream:
          bindings:
            handleProducerEvent-in-0:    # handleProducerEvent is as same as method name in consumer where this consumer is used.
              destination: producer.exchange
              group: handleProducerEvent-group
              content-type: application/json

          rabbit:
            bindings:
              handleProducerEvent-in-0:
                producer:
                  routing-key-expression: "'producer.tracking'"
    ```
  - Testing Stream Consumer
    - Stream RabbitMQ Producer on **http://localhost:8080/api/rabbitmq/stream**
    ![StreamRabbitMQProducer](images/StreamRabbitMQProducer.png)
    - Stream Rabbit Consumer is:
    ![StreamRabbitMQConsumer](images/StreamRabbitMQConsumer.png)

- ### Transitioning from Spring cloud stream RabbitMQ to Kafka:
  - Dependencies are same in both Producer and Consumer:
    ```xml
    <!--	Stream Dependency	-->
		<dependency>
			<groupId>org.springframework.cloud</groupId>
			<artifactId>spring-cloud-stream</artifactId>
		</dependency>
		<!-- Kafka -->
		<dependency>
			<groupId>org.springframework.cloud</groupId>
			<artifactId>spring-cloud-stream-binder-kafka</artifactId>
		</dependency>
		<!-- Kafka -->
		<dependency>
			<groupId>org.springframework.boot</groupId>
			<artifactId>spring-boot-starter-jackson</artifactId>
		</dependency>
		<!--	Stream Dependency	-->
    ```
  - No codes are there and is as same as stream rabbitmq.
  - Configuration changes are:
    ```yaml
    #########--->[Stream Producer Kafka]<---#########
    spring:
      application:
        name: producer

      cloud:
        stream:
          bindings:
            getInstanceInfo-out-0:
              destination: producer.exchange
              content-type: application/json

          kafka:
            binder:
              brokers: localhost:9092
    #########--->[Stream Producer Kafka]<---#########

    #########--->[Stream Consumer Kafka]<---#########
    spring:
      application:
        name: producer

      cloud:
        function:
          definition: handleProducerEvent
        stream:
          bindings:
            handleProducerEvent-in-0:
              destination: producer.exchange
              group: handleProducerEvent-group
              content-type: application/json
          kafka:
            binder:
              brokers: localhost:9092
    #########--->[Stream Consumer Kafka]<---#########
    ```
  - Testing:
    ![StreamKafkaProducer](images/StreamKafkaProducer.png)
    ![StreamKafkaConsumer](images/StreamKafkaConsumer.png)


## Different Messaging Models:
- ### Queue [Point-to-Point Messaging Model]
  - One message is delivered to one consumer only.
  - Means one request will be go to queue and consumer will pick it and process it and others don't see it.
    ```text
    +-----------+                        +----------+
    |           |                        |          |
    | Producer  | ---------------------> | Consumer |
    |           |                        |          |
    +-----------+                        +----------+
    ```
- ### Publish-Subscribe [Pub-Sub Model]
  - Messages are broadcasted to multiple subscribers.
  - Each consumer (youtube subscriber) will get message (video).
    ```text
    +-----------+             +--------> [ Consumer ]
    |           |             |           
    | Producer  | ------------|--------> [ Consumer ]
    |           |             |          
    +-----------+             +--------> [ Consumer ]
    ```
- ### What sort of model does RabbitMQ and Kafka follows?
  - RabbitMQ is mainly built around Queue (Point-to-Point) but it can do Pub-Sub using fanout/topic exchanges.
  - kafka is naturally built for Pub-Sub (events are broadcasted to anyone interested), though it can also mimic queue-like behaviour.
- ### RabbitMQ vs Kafka
  | Feature | RabbitMQ | Kafka |
  |---|---|---|
  | **Message Model** | Traditional messaging (push-based). | Streaming platform (pull-based, event log). |
  | **Delivery Style** | Messages are pushed to consumers. | Consumers pull messages when ready. |
  | **Persistence** | Messages are persisted until delivered or expiring. | Events are stored for a fixed time (like 7 days), even after consumption. |
  | **Ordering** | Per queue — not global. | Per partition — very strict ordering inside partitions. |
  | **Scaling** | Good for many queues and many consumers, not optimized for millions/sec throughput. | Designed for huge scale, high-throughput (millions of events/sec). |
  | **Use Case** | Tasks, commands, small reliable messages, RPC-style comms. | Event sourcing, real-time analytics, data streaming, pipelines. |
  | **Acknowledgement** | ACK/NACK per message. | Offset tracking — consumers remember their read position. |
  | **Latency** | Very low (good for real-time communication). | Slightly higher, optimized for huge volume and replaying old messages. |
  | **Message Replay** | Hard — once consumed and deleted, can't get it back. | Easy — consumer can re-read old events from Kafka. |
  | **Built-in Routing** | Exchanges (direct, fanout, topic) provide smart routing. | No built-in routing; you manage topics and partitions. |
  | **Streaming Support** | Yes (newer versions) via RabbitMQ Streams plugin — but still maturing. | Built from day 1 for streaming. |
  | **Setup and Management** | Simple to medium complexity. | Heavier setup (ZooKeeper needed sometimes), tuning needed. |
  - #### Choose RabbitMQ when
    - You need fast, reliable delivery of small messages (e.g., order placed → send email).
    - You want built-in routing logic (direct, topic, fanout exchanges).
    - You want to acknowledge or retry individual messages easily.
    - You are building task queues (e.g., send SMS, generate PDF).
    - You don't need to store data long term - just deliver and forget.
  - #### Choose Kafka when
    - You need to store and stream huge volumes of data long-term (logs, events, metrics).
    - You want to replay events (analytics, rebuilding state, event sourcing).
    - You have many consumers reading the same data independently.
    - You want to build real-time data pipelines (stream processing, machine learning ingestion).
    - You care more about scalability and throughput than super-low latency.

## Security using KeyCloak:
- ### KeyCloak
- ### KeyCloak Installation & Setup:
  - Refer [KeyCloak Docker stup documents](https://www.keycloak.org/getting-started/getting-started-docker)
  - Using docker command we can install it in local like:
    ```powershell
    docker run -d -p 127.0.0.1:8443:8080 -e KC_BOOTSTRAP_ADMIN_USERNAME=admin -e KC_BOOTSTRAP_ADMIN_PASSWORD=admin quay.io/keycloak/keycloak:26.8.2 start-dev
    ```
    - In local, it runs on **http://localhost:8443/** and username is admin and password is admin by default.
- ### KeyCloak Screens:
  - Login Screen
  ![KeyCloakLoginPage](images/KeyCloakLoginPage.png)
  - Home Screen
  ![KeyCloakHomePage](images/KeyCloakHomePage.png)
  - Creating Users:
    ```text
    [Users] -> [Add user] -> [Fill all details or just username] -> [Create] ->
    [Role Mapping Tab] -> [Assign Role] -> [Realm Roles] -> [Admin] -> [Assign]
    [Credentials Tab] -> [Set Password] -> [Save] -> [Details Tab] -> [Save]
    ```
    ![KeyCloakUser](images/KeyCloakUser.png)
- ### KeyCloak Core Concepts:
  - #### KeyCloack Server:
    - This is the main system that runs and manages everything. It gives you:
      - A login screen.
      - A dashboard to manage users and apps.
      - APIs to connect your app with Keycloak.
  - #### Realm:
    - A Realm is like a workspace or a group inside Keycloak.
  - #### Clients
    - A Client is just an **application** (web, mobile, API) that connects to keycloak for login.
  - #### Users
    - These are the **actual users** - Employees, Customers, Admns.
  - #### Roles
    - Roles define **permissions**.
  - #### Identity Providers
    - KeyCloak supports this using **Identity Providers**.
  - #### Protocols:
    - These are the **languages** Keycloack uses to talk to apps.
    - These are:
        - OIDC (OpenID COnnect) and
        - SAML
  - #### Summary
    | Term | Think of it As... | Example |
    | --- | --- | --- |
    | Realm | Group of users + apps | HR Realm, Sales Realm |
    | Client | An app that uses KeyCloack login | React App, mobile App |
    | User | A person who logs in | gomad, rogo |
    | Role | What a user can do | viewer, admin, editor |
    | Identity Provider | External login option | Google, Github, Facebook |
    | OIDC/SAML | Protocols for secure login communication | App <--> Keycloak login handshake |
    | | | |
- ### Different protocols for authentication with Keycloak:
  - An authentication protocol is like a set of rules that helps 2 systems **talk securely** when loggin in a user. Keycloak uses 2 authentication protocols viz., **OIDC** and **SAML**.
  - #### OIDC (OpenID connect)
    - Modern and used in most app because of its light weight in nature.
    - Built on top of OAuth2
    - Uses JWT tokens.
    - Works with modern apps: React, Angular, Springboot, Node.js, mobile apps.
    - If you're building modern web/mobile apps, use OIDC.
  - #### SAML (Security Assertion Markup Language)
    - Used in older enterprise apps.
    - Based on XML.
    - Often used in large organizations and legacy systems.
    - More common in Java EE, Older ERP systems, or SaaS apps like Salesforce.
    - If you're integrating older enterprise apps, use OIDC.
  - #### Some differences:
    | Feature | OIDC | SAML |
    | --- | --- | --- |
    | Format | JSON (JWT Tokens) | XML |
    | Token Type | Access/ID tokens | SAML Assertions |
    | Easier to Integrate | ✅ Yes | ❌ Not as easy |
    |  |  |  |
- ### OAuth2.0 and Different flows:
  - Before OAuth, we have to share our credentials with the application all the time. With this, **problems** can be like:
    - Security risk
    - Limited control
    - Inconvenience.
  - OAuth (Open Authorization) is a **standard protocol** that allows users to **grant third-party applications** access to their information without sharing their passwords.
  - OAuth is need to enable secure and easy access to user information by third-party applications without compromising the users' credentials (like passwords).
  - #### Flow of OAuth2.0 working:
    - User clicks **Login with Google**
    - App sends you to Google to login in.
    - You give permissions & Google says "OK".
    - App receives a authorization code from Google.
    - App uses that code to talk to Google (but not your password) and get access token.
    - App further uses that token to get necessary details from Google.
    - ##### Why this is secure ?
      - Authorization code is temporary and short-lived.
      - Password is entered on Google's secure login page but not on App.
      - Token is exchanged server-to-server and not visible in the browser.
  - #### Some key terms w.r.t OAuth:
    - **Resource Owner (User)**: person who owns the account.
    - **Third-Party Application**: Application which wants access to your account.
    - **Resource Server**: This is the server that holds the data that application wants to access.
    - **Authorization Server**: This server handles the authentication (logging in) and authorization (granting permissions).
    - **Client**: This is the application that requests access to the resource server on behalf of the user.
  - #### OAUTH2.0 Flows:
    - ##### Authorization Code flow:
      - used by web apps and backend server.
      - this involves making use of authorization code which is returned by authorization server and backend exchanges it for a token.
      - Since code is involved, it is called as Authorization code flow.
    ##### Authorization Code flow with PKCE:
      - It is more secure than first flow and if there is frontend application, then this flow is highly recommened.
    ##### Client Credentials flow:
      - If there is machine-to-machine communication or server-to-server communication, then this is recommened. 
      - There will be no login screen, just involves making use of tokens only.
- ### Implementing Authorization Code Flow:
  - #### Dependencies needed:
    - Web 
    - OAuth2.0 Client
  - #### KeyCloack Side Settings:
    - Create realm: [Manage Realms] -> [Create Realm] -> [Create] -> [Click on Master to make it Current Realm if you want to]
    ![KeyCloakCreateRealm](images/KeyCloakCreateRealm.png)
    ![KeyCloakAllRealms](images/KeyCloakAllRealms.png)
    - Creating Client: General Settings [Clients] -> [Create Client]
    ![KeyCloakCreatingClient](images/KeyCloakCreatingClient.png)
    - Entering Client ID:
    ![KeyCloakClientCreation1](images/KeyCloakClientCreation1.png)
    - Creating Client: Capability Config
    ![KeyCloakClientCreation2](images/KeyCloakClientCreation2.png)
    - On making chnages: Enable Client Authorization and Direct Access Grants.
    ![KeyCloakClientCreation3](images/KeyCloakClientCreation3.png)
    - Creating Client: Login Settings
    ![KeyCloakClientCreation4](images/KeyCloakClientCreation4.png)
    - Review and Save:
    - Getting client secret: [Clients] -> [oauth2-gomad-auth-code-flow] -> [Credentials Tab]
    ![KeyCloakClientCreation7](images/KeyCloakClientCreation7.png)
    - Getting **OpenID Endpoint Configuration**: [here](http://localhost:8443/realms/gomad/.well-known/openid-configuration)
    ![KeyCloakClientCreation8](images/KeyCloakClientCreation8.png)
    - It gives like below and get value of **issuer**
    ![KeyCloakClientCreation9](images/KeyCloakClientCreation9.png)
    - Creating users in gomad realm. So make it Current realm.
    ![KeyCloakClientCreation10](images/KeyCloakClientCreation10.png)
    - Create users in gomad realm by [Users] -> [Create User]
    - If you have any json file, using that also we can import the client.  [Clients] -> [Import Client] and import [oauth2-gomad-auth-code-flow.json](./keycloak_jsons/oauth2-gomad-auth-code-flow.json) which I have configured for this project.
      
  - #### Configuration setting in springboot:
    ```yaml
    spring:
      application:
        name: auth-code-flow

      security:
        oauth2:
          client:
            registration:
              oauth2-gomad-auth-code-flow:
                client-id: oauth2-gomad-auth-code-flow
                client-secret: a9PmBohk7OyVs8MBqDdiwKZW3vCX3pltwyYrhiffxzvKV47SCxJpGhQoHZrNMf84dIePCNIHuqP91iDC6BA8qP
                scope:
                  - openid
                  - profile
                  - roles
                  - email
                authorization-grant-type: authorization_code
                redirect-uri: "{baseUrl}/login/oauth2/code/{registrationId}"

            provider:
              oauth2-gomad-auth-code-flow:
                issuer-uri: http://localhost:8443/realms/gomad
      ```
  - #### Code:
    ```java
    package com.gomad.auth_code_flow.controllers;

    import org.springframework.http.HttpStatus;
    import org.springframework.http.ResponseEntity;
    import org.springframework.web.bind.annotation.GetMapping;
    import org.springframework.web.bind.annotation.RequestMapping;
    import org.springframework.web.bind.annotation.RestController;

    import java.util.HashMap;
    import java.util.Map;

    @RestController
    @RequestMapping("/api/home")
    public class HomeController {

        @GetMapping("/")
        public ResponseEntity<Map<String, Object>> home(){
            Map<String, Object> userData = new HashMap<>();
            userData.put("message", "Welcome Home..!");
            return new ResponseEntity<>(userData, HttpStatus.OK);
        }

        @GetMapping("/details")
        public ResponseEntity<Map<String, Object>> userDetails(OAuth2AuthenticationToken token){
            Map<String, Object> userData = new HashMap<>();
            System.out.println(token.toString());
            System.out.println(token.getPrincipal().toString());
            userData.put("email", token.getPrincipal().getAttribute("email"));
            userData.put("name", token.getPrincipal().getAttribute("name"));
            userData.put("message", "Welcome Home..!");
            return new ResponseEntity<>(userData, HttpStatus.OK);
        }
    }
    ```
    - Above **OAuth2AuthenticationToken token** and token.toString() will log like:
      ```
      OAuth2AuthenticationToken [Principal=Name: [1d9132b2-60f4-411b-8ba3-ab45ac9ae803], Granted Authorities: [[OIDC_USER, SCOPE_email, SCOPE_openid, SCOPE_profile]], User Attributes: [{at_hash=8_q9aMFJNc0cCyBmJE-5_w, sub=1d9132b2-60f4-411b-8ba3-ab45ac9ae803, email_verified=false, iss=http://localhost:8443/realms/gomad, typ=ID, preferred_username=roshini, given_name=roshini, nonce=fupsS9bD4HuYqjXdLdWDasEXqPIZX_W5ceJbhJoRrPQ, sid=EfOzSxDdOGGtqqEzMZKpZ_Ec, aud=[oauth2-gomad-auth-code-flow], acr=0, azp=oauth2-gomad-auth-code-flow, auth_time=2026-12-10T14:19:45Z, name=roshini saragadam, exp=2026-12-10T14:29:06Z, family_name=saragadam, iat=2026-12-10T14:24:06Z, email=roshini@gmail.com, jti=c524d7d3-6333-5996-b2e6-e26efb0a41b6}], Credentials=[PROTECTED], Authenticated=true, Details=WebAuthenticationDetails [RemoteIpAddress=0:0:0:0:0:0:0:1, SessionId=7B71313CE88CEE8840733AF10D48B2D4], Granted Authorities=[OIDC_USER, SCOPE_email, SCOPE_openid, SCOPE_profile]]
      ```
    - **token.getPrincipal().toString()** returns like:
      ```
      Name: [1d9132b2-60f4-411b-8ba3-ab45ac9ae803], Granted Authorities: [[OIDC_USER, SCOPE_email, SCOPE_openid, SCOPE_profile]], User Attributes: [{at_hash=aUoz3suZAO6IMle8fcIrlw, sub=1d9132b2-60f4-411b-8ba3-ab45ac9ae803, email_verified=false, iss=http://localhost:8443/realms/gomad, typ=ID, preferred_username=roshini, given_name=roshini, nonce=6En_-AJmr4MnmRrytVlgLaRSYo-mHyotyPmqT9FDfwE, sid=EfOzSxDdOGGtqqEzMZKpZ_Ec, aud=[oauth2-gomad-auth-code-flow], acr=0, azp=oauth2-gomad-auth-code-flow, auth_time=2026-12-10T14:19:45Z, name=roshini saragadam, exp=2026-12-10T14:45:11Z, family_name=saragadam, iat=2026-12-10T14:40:11Z, email=roshini@gmail.com, jti=5c22e913-981d-1bd8-379d-d742e05e5903}]
      ```
  - #### Testing:
    - Accessed **http://localhost:8080/api/home
    ![KeyCloakCodeTesting1](images/KeyCloakCodeTesting1.png)
    - But it redirected to redirect to some url and in console, you can see redirect uri.
    ![KeyCloakCodeTesting2](images/KeyCloakCodeTesting2.png)

- ### Implementing Client Credentials Flow:
  - Need: It is an OAuth2.0 flow used when machines (not users) talk to each other.
  - Example: Here task management API will be run automatically and generate reporting.
    ```text
    +----------------------+                     +----------------------+
    |                      |                     |                      |
    | Task Management API  | ===================>|       Reporting      |
    |                      |                     |                      |
    +----------------------+                     +----------------------+
    ```
  - In this flow will be
    ```text
    +----------+                                                 +----------+
    |          | ---------[ Send Client ID and Secret ]--------->|          |
    |  Client  |                                                 |  Auth    |
    |          | <--------[    Return Access Token    ]----------| Server   |
    +----------+                                                 +----------+
      ^    |
      |    |                                                      +----------+
      |    |                                                      |          |
      |    +----[ Send Request With Authorization Header ]------> |   API    |
      |                                                           |(Resource)|
      +---------[   Access Protected Data  ]--------------------- +----------+
    ```
  - When to use?
    - System-to-system (machine-to-machine) calls.
    - Backend jobs, cron tasks, microservice communications.
    - No end-users interaction required.

  - End-to-End Execution Flowchart

    ```mermaid
    flowchart TD
        A([Application Startup: Spring Context Ready]) --> B[CommandLineRunner Executes Task]
        B --> C["Build OAuth2AuthorizeRequest<br>('keycloak-client', 'machine')"]
        C --> D["OAuth2AuthorizedClientManager.authorize()"]
        D --> E{Valid, Unexpired Token<br>in RAM Cache?}

        E -- No --> F["POST /token to Keycloak<br>(Client ID + Client Secret)"]
        F --> G[Receive New JWT & Store<br>in InMemory Cache]
        G --> H[Extract Raw JWT Access Token]

        E -- Yes --> H

        H --> I["RestClient Builds GET Request to service2/data<br>(Header: Authorization: Bearer &lt;JWT&gt;)"]
        I --> J[".retrieve() Sends Request to Service 2"]
        J --> K{HTTP Response Status<br>2xx Success?}

        K -- No --> L[Throws RestClientResponseException]
        K -- Yes --> M["Deserialize JSON Body via ParameterizedTypeReference<br>(Converts JSON → Map&lt;String, Object&gt;)"]
        M --> N["Extract 'message' & Print Output"]
    ```
    ![OAuth2 Client Credentials Flowchart](images/oauth2-flow.svg)
  - OAuth2 Client Credentials Architecture (Machine-to-Machine)
    When a backend service calls another protected microservice without a logged-in human user, it uses the OAuth2 Client Credentials grant flow:
    1. **ClientRegistrationRepository** (Configuration Source):
      • Auto-configured by Spring Boot from your spring.security.oauth2.client properties.
      • Stores the identity provider's token-uri along with the client's client-id, client-secret, authorization-grant-type, and scope.
    2. **OAuth2AuthorizedClientService** (Token Cache):
      • Backed by an in-memory store (InMemoryOAuth2AuthorizedClientService) that caches active access tokens in RAM.
      • Prevents your application from making redundant network calls to Keycloak on every outgoing API request.
    3. **OAuth2AuthorizedClientManager** (Token Orchestrator):
      • Uses AuthorizedClientServiceOAuth2AuthorizedClientManager, which is specifically designed for background tasks, schedulers, and startup runners (CommandLineRunner) where no active HTTP servlet request or user session exists.
      • Configured with a clientCredentials() provider so it knows how to authenticate directly with the authorization server (Keycloak).
      • When authorize() is called, it checks the cache first; if no valid token exists (or if the cached token has expired), it automatically requests a new JWT from Keycloak.
  - Code: Here we create 2 projects namely Resource (API) and Pure-Client(API Consumer).
  - Resource:
    - Dependencies needed:
      - Web
      - OAuth Resource
    - Yaml configuration:
      ```yaml
      spring:
        application:
          name: resource

        security:
          oauth2:
            resourceserver:
              jwt:
                issuer-uri: http://localhost:8443/realms/gomad

      server:
        port: 8082
      ```
    - Code Change: 
      - package com.gomad.resource.SecurityConfig;
        ```java
        package com.gomad.resource;

        import org.springframework.context.annotation.Bean;
        import org.springframework.context.annotation.Configuration;
        import org.springframework.security.config.Customizer;
        import org.springframework.security.config.annotation.web.builders.HttpSecurity;
        import org.springframework.security.web.SecurityFilterChain;

        @Configuration
        public class SecurityConfig {

            @Bean
            public SecurityFilterChain filterChain(HttpSecurity http) {
                return http
                        .authorizeHttpRequests(req -> req.anyRequest().authenticated())
                        .oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()))
                        .build();
            }
        }
        ```
      - Controller:
        ```java
        @RestController
        public class DataController {

            @GetMapping("/data")
            public ResponseEntity<Map<String, Object>> home(){
                Map<String, Object> userData = new HashMap<>();
                userData.put("message", "Welcome Home..!");
                return new ResponseEntity<>(userData, HttpStatus.OK);
            }
        }
        ```

  - Pure Client:
    - Dependencies needed:
      - Web
      - OAuth2 Client
    - YAML Configuration:
      ```yaml
      spring:
        application:
          name: pure-client

        security:
          oauth2:
            client:
              registration:
                keycloak-client:
                  client-id: oauth2-gomad-client-credentials-flow
                  client-secret: 3WwCLGfTttuhXUHsKBiTlE0ZGT23BTQX4mtLnn6ThbO0a9pRcTEU5LvlO5DaUuiDqF1VkmRaEhVyGe2LQPyLCO
                  authorization-grant-type: client_credentials
                  scope:
                    - openid
              provider:
                keycloak-client:
                  token-uri: http://localhost:8443/realms/gomad/protocol/openid-connect/token

      service2:
        url: http://localhost:8082

      server:
        port: 8081
      ```
    - Code Changes:
      ```java
      package com.gomad.pure_client;

      import org.springframework.beans.factory.annotation.Value;
      import org.springframework.boot.CommandLineRunner;
      import org.springframework.context.annotation.Bean;
      import org.springframework.context.annotation.Configuration;
      import org.springframework.core.ParameterizedTypeReference;
      import org.springframework.http.HttpHeaders;
      import org.springframework.security.oauth2.client.*;
      import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
      import org.springframework.web.client.RestClient;

      import java.util.Map;

      /**
      * @Configuration tells Spring that this class contains @Bean factory methods.
      * Spring processes this class at startup to register and manage the returned objects in the ApplicationContext.
      */
      @Configuration
      public class ClientController {

          /**
          * Creates and registers a synchronous HTTP client bean used to make outgoing REST calls.
          * In Spring Boot 4.x, RestClient auto-configuration is modularized, so instantiating it
          * via RestClient.create() ensures a ready-to-use client with default message converters (like Jackson for JSON).
          */
          @Bean
          public RestClient restClient() {
              return RestClient.create(); // Initializes a default RestClient instance
          }

          /**
          * Configures storage for authorized OAuth2 clients (access tokens, refresh tokens, metadata).
          *
          * @param clientRegistrationRepository Auto-configured by Spring Boot from your `spring.security.oauth2.client.registration` properties in application.yml.
          * @return An in-memory store that caches tokens while the application is running so you don't hit Keycloak on every single request.
          */
          @Bean
          public OAuth2AuthorizedClientService auth2AuthorizedClientService(ClientRegistrationRepository clientRegistrationRepository) {
              return new InMemoryOAuth2AuthorizedClientService(clientRegistrationRepository);
          }

          /**
          * Configures the central manager responsible for authorizing OAuth2 clients and refreshing expired tokens.
          *
          * @param repos         Holds the Keycloak client configuration (client-id, client-secret, token-uri).
          * @param clientService The in-memory storage bean defined above where fetched tokens are saved.
          * @return A configured manager specifically built for background/service-to-service execution (outside an HTTP servlet request).
          */
          @Bean
          public OAuth2AuthorizedClientManager auth2AuthorizedClientManager(ClientRegistrationRepository repos, OAuth2AuthorizedClientService clientService) {
              // AuthorizedClientServiceOAuth2AuthorizedClientManager is used instead of DefaultOAuth2AuthorizedClientManager
              // because this runs in a CommandLineRunner (no active user HTTP request/session exists).
              var manager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(repos, clientService);

              // Explicitly enables the OAuth2 "client_credentials" grant type (machine-to-machine authentication).
              OAuth2AuthorizedClientProvider provider = OAuth2AuthorizedClientProviderBuilder.builder()
                      .clientCredentials()
                      .build();

              // Attaches the client_credentials provider to the manager so it knows how to request tokens from Keycloak.
              manager.setAuthorizedClientProvider(provider);

              return manager;
          }

          /**
          * Defines a startup task that executes automatically right after the Spring ApplicationContext finishes loading.
          *
          * @param manager     Injected OAuth2AuthorizedClientManager bean to fetch the JWT access token.
          * @param restClient  Injected RestClient bean to call the downstream microservice.
          * @param service2Url Injects the value of `service2.url` (http://localhost:8082) from application.yml.
          * @return A CommandLineRunner lambda containing the startup execution logic.
          */
          @Bean
          public CommandLineRunner run(OAuth2AuthorizedClientManager manager,
                                      RestClient restClient,
                                      @Value("${service2.url}") String service2Url) {
              // Lambda representing CommandLineRunner's `void run(String... args)` method
              return args -> {

                  // 1. Build an authorization request specifying which OAuth2 client configuration to use:
                  //    - "keycloak-client" matches `spring.security.oauth2.client.registration.keycloak-client` in application.yml.
                  //    - "machine" is an arbitrary principal name used as a cache key in InMemoryOAuth2AuthorizedClientService since there is no logged-in human user.
                  var authRequest = OAuth2AuthorizeRequest
                          .withClientRegistrationId("keycloak-client")
                          .principal("machine")
                          .build();

                  // 2. Ask the manager to authorize the client.
                  //    - If a valid, unexpired token is already cached in memory, it returns it immediately.
                  //    - Otherwise, it makes a POST request to Keycloak's token-uri with client_id and client_secret to get a new JWT.
                  var client = manager.authorize(authRequest);

                  // 3. Extract the raw JWT string from the authorized client object.
                  String token = client.getAccessToken().getTokenValue();

                  // 4. Execute the HTTP GET request to Service 2 using the fluent RestClient API:
                  Map<String, Object> response = restClient.get()                          // Start building an HTTP GET request
                          .uri(service2Url + "/data")                                      // Set target endpoint: http://localhost:8082/data
                          .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)            // Attach the JWT in the `Authorization: Bearer <token>` header
                          .retrieve()                                                      // Send the request and prepare to extract the response (throws exception on 4xx/5xx errors)
                          .body(new ParameterizedTypeReference<>() {});                    // Deserialize the JSON response body into a Map<String, Object> (ParameterizedTypeReference preserves generic types at runtime)

                  // 5. Read the "message" key from the deserialized JSON map and print it to the console.
                  System.out.println(response.get("message"));
              };
          }
      }
      ```
  
  - Key Cloak Settings:
    - General Settings:
      ![KeyCloakClientCredentialsGeneralSettings](images/KeyCloakClientCredentialsGeneralSettings.png)
    - Capability Config:
      ![KeyCloakClientCredentialsCapabilityConfig](images/KeyCloakClientCredentialsCapabilityConfig.png)
    - Token URI:
      [Realm Settings] -> [End Points] -> [OpenID Endpoint Configuration] -> [token_endpoint]
    - Importing:
      - You can import using json from [oauth2-gomad-client-credentials-flow.json](./keycloak_jsons/oauth2-gomad-client-credentials-flow.json)
  - Testing:
    - Now Resource is running on 8082 and exposing an API "/data".
    - Since we have created CommandLineRunner in Pure-Client, on app launch, it will console on to the screen like:
    ![KeyCloakClientCredentialsClientTesting](images/KeyCloakClientCredentialsClientTesting.png)

- ### Implementing Client Credentials Flow: Client as OAuth2 Client and Resource Server:
  - Here instead of pure machine to machine communication, we create a client which will be have an end-point and in which machine to machine communication will happen.
  - So for this we need **client** and **resource-server** which was already setup and so we need to create **client** 
  - Dependencies needed are:
    - Web
    - OAuth2 Client
    - OAuth2 Resource Server [because it will act as resource server for authentication]
  - Configuration changes: [It will need configurations of both pure-client and resource server]
    ```yaml
    spring:
      application:
        name: client

      security:
        oauth2:
          # Resource config 
          resourceserver:
            jwt:
              issuer-uri: http://localhost:8443/realms/gomad  
          # Client config
          client:
            registration:
              keycloak-client:
                client-id: oauth2-gomad-client-credentials-flow
                client-secret: 3WwCLGfTttuhXUHsKBiTlE0ZGT23BTQX4mtLnn6ThbO0a9pRcTEU5LvlO5DaUuiDqF1VkmRaEhVyGe2LQPyLCO
                authorization-grant-type: client_credentials
                scope:
                  - openid
            provider:
              keycloak-client:
                token-uri: http://localhost:8443/realms/gomad/protocol/openid-connect/token

    service2:
      url: http://localhost:8082
    ```
  - Code changes:
    ```java
    <!-- SecurityConfig -->
    @Configuration
    public class SecurityConfig {

        @Bean
        public SecurityFilterChain filterChain(HttpSecurity http) {
            return http
                    .authorizeHttpRequests(req -> req.anyRequest().authenticated())
                    .oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()))
                    .build();
        }
    }
    <!-- SecurityConfig -->


    <!-- Client Configuration -->
    package com.gomad.client;

    import org.springframework.context.annotation.Bean;
    import org.springframework.context.annotation.Configuration;
    import org.springframework.security.oauth2.client.*;
    import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
    import org.springframework.web.client.RestClient;

    /**
    * @Configuration tells Spring that this class contains @Bean factory methods.
    * Spring processes this class at startup to register and manage the returned objects in the ApplicationContext.
    */
    @Configuration
    public class ClientConfiguration {

        /**
        * Creates and registers a synchronous HTTP client bean used to make outgoing REST calls.
        * In Spring Boot 4.x, RestClient auto-configuration is modularized, so instantiating it
        * via RestClient.create() ensures a ready-to-use client with default message converters (like Jackson for JSON).
        */
        @Bean
        public RestClient restClient() {
            return RestClient.create(); // Initializes a default RestClient instance
        }

        /**
        * Configures storage for authorized OAuth2 clients (access tokens, refresh tokens, metadata).
        *
        * @param clientRegistrationRepository Auto-configured by Spring Boot from your `spring.security.oauth2.client.registration` properties in application.yml.
        * @return An in-memory store that caches tokens while the application is running so you don't hit Keycloak on every single request.
        */
        @Bean
        public OAuth2AuthorizedClientService auth2AuthorizedClientService(ClientRegistrationRepository clientRegistrationRepository) {
            return new InMemoryOAuth2AuthorizedClientService(clientRegistrationRepository);
        }

        /**
        * Configures the central manager responsible for authorizing OAuth2 clients and refreshing expired tokens.
        *
        * @param repos         Holds the Keycloak client configuration (client-id, client-secret, token-uri).
        * @param clientService The in-memory storage bean defined above where fetched tokens are saved.
        * @return A configured manager specifically built for background/service-to-service execution (outside an HTTP servlet request).
        */
        @Bean
        public OAuth2AuthorizedClientManager auth2AuthorizedClientManager(ClientRegistrationRepository repos, OAuth2AuthorizedClientService clientService) {
            // AuthorizedClientServiceOAuth2AuthorizedClientManager is used instead of DefaultOAuth2AuthorizedClientManager
            // because this runs in a CommandLineRunner (no active user HTTP request/session exists).
            var manager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(repos, clientService);

            // Explicitly enables the OAuth2 "client_credentials" grant type (machine-to-machine authentication).
            OAuth2AuthorizedClientProvider provider = OAuth2AuthorizedClientProviderBuilder.builder()
                    .clientCredentials()
                    .build();

            // Attaches the client_credentials provider to the manager so it knows how to request tokens from Keycloak.
            manager.setAuthorizedClientProvider(provider);

            return manager;
        }
    }
    <!-- Client Configuration -->

    <!-- Proxy Controller -->
    @RestController
    public class ProxyController {

        @Autowired
        private Service2Client client;

        @GetMapping("/proxy")
        public ResponseEntity<Map<String, Object>> getData(){
            Map<String, Object> resp = new HashMap<>();
            resp.put("withDirectToken", client.fetchDataWithDirectToken());
            resp.put("withTokenAndAccessToken", client.fetchDataWithTokenAndAccessToken());
            return new ResponseEntity<>(resp, HttpStatus.OK);
        }
    }
    <!-- Proxy Controller -->

    <!-- Service to Client API Call -->
    package com.gomad.client;

    import org.springframework.beans.factory.annotation.Value;
    import org.springframework.core.ParameterizedTypeReference;
    import org.springframework.http.HttpHeaders;
    import org.springframework.security.core.Authentication;
    import org.springframework.security.core.context.SecurityContextHolder;
    import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
    import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
    import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
    import org.springframework.stereotype.Service;
    import org.springframework.web.client.RestClient;

    import java.util.Map;

    @Service
    public class Service2Client {

        private final RestClient restClient;
        private final OAuth2AuthorizedClientManager manager;

        @Value("${service2.url}")
        String service2Url;

        public Service2Client(RestClient restClient, OAuth2AuthorizedClientManager manager) {
            this.restClient = restClient;
            this.manager = manager;
        }

        public Map<String, Object> fetchDataWithTokenAndAccessToken(){
            // 1. Build an authorization request specifying which OAuth2 client configuration to use:
            //    - "keycloak-client" matches `spring.security.oauth2.client.registration.keycloak-client` in application.yml.
            //    - "machine" is an arbitrary principal name used as a cache key in InMemoryOAuth2AuthorizedClientService since there is no logged-in human user.
            var authRequest = OAuth2AuthorizeRequest
                    .withClientRegistrationId("keycloak-client")
                    .principal("machine")
                    .build();

            // 2. Ask the manager to authorize the client.
            //    - If a valid, unexpired token is already cached in memory, it returns it immediately.
            //    - Otherwise, it makes a POST request to Keycloak's token-uri with client_id and client_secret to get a new JWT.
            var client = manager.authorize(authRequest);

            // 3. Extract the raw JWT string from the authorized client object.
            String token = client.getAccessToken().getTokenValue();

            // 4. Execute the HTTP GET request to Service 2 using the fluent RestClient API:
            Map<String, Object> response = restClient.get()                          // Start building an HTTP GET request
                    .uri(service2Url + "/data")                                      // Set target endpoint: http://localhost:8082/data
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)            // Attach the JWT in the `Authorization: Bearer <token>` header
                    .retrieve()                                                      // Send the request and prepare to extract the response (throws exception on 4xx/5xx errors)
                    .body(new ParameterizedTypeReference<>() {});                    // Deserialize the JSON response body into a Map<String, Object> (ParameterizedTypeReference preserves generic types at runtime)
            response.put("token", token);

            // 5. Read the "message" key from the deserialized JSON map and print it to the console.
            return response;
        }

        public Map<String, Object> fetchDataWithDirectToken(){
            // 1. Build an authorization request specifying which OAuth2 client configuration to use:
            //    - "keycloak-client" matches `spring.security.oauth2.client.registration.keycloak-client` in application.yml.
            //    - "machine" is an arbitrary principal name used as a cache key in InMemoryOAuth2AuthorizedClientService since there is no logged-in human user.
            var authRequest = OAuth2AuthorizeRequest
                    .withClientRegistrationId("keycloak-client")
                    .principal("machine")
                    .build();

            // 2. Ask the manager to authorize the client.
            //    - If a valid, unexpired token is already cached in memory, it returns it immediately.
            //    - Otherwise, it makes a POST request to Keycloak's token-uri with client_id and client_secret to get a new JWT.
    //        var client = manager.authorize(authRequest);

            // 3. Extract the raw JWT string from the authorized client object.
    //        String token = client.getAccessToken().getTokenValue();

            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String token = null;

            if(auth instanceof JwtAuthenticationToken jwt){
                token = jwt.getToken().getTokenValue();
            }

            // 4. Execute the HTTP GET request to Service 2 using the fluent RestClient API:
            Map<String, Object> response = restClient.get()                          // Start building an HTTP GET request
                    .uri(service2Url + "/data")                                      // Set target endpoint: http://localhost:8082/data
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)            // Attach the JWT in the `Authorization: Bearer <token>` header
                    .retrieve()                                                      // Send the request and prepare to extract the response (throws exception on 4xx/5xx errors)
                    .body(new ParameterizedTypeReference<>() {});                    // Deserialize the JSON response body into a Map<String, Object> (ParameterizedTypeReference preserves generic types at runtime)
            response.put("token", token);
            // 5. Read the "message" key from the deserialized JSON map and print it to the console.
            return response;
        }
    }
    <!-- Service to Client API Call -->
    ```
  - Here, in general OAuth server sends token and again we will generate new access token but since client is working as both, we can use them directly and also it is a good practise, since while creating token, we define scope and now if we create access token, it might get tampered. Code changes are:
    ```java
    <!-- fetch Data With Token And Access-Token -->
    var authRequest = OAuth2AuthorizeRequest
                .withClientRegistrationId("keycloak-client")
                .principal("machine")
                .build();
    
    String token = client.getAccessToken().getTokenValue();
    <!-- fetch Data With Token And AccessToken -->


    <!-- fetch Data With Direct-Token -->
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    String token = null;

    if(auth instanceof JwtAuthenticationToken jwt){
        token = jwt.getToken().getTokenValue();
    }
    <!-- fetch Data With Direct-Token -->


    <!-- Common API Call -->
    Map<String, Object> response = restClient.get()                          
            .uri(service2Url + "/data")                                      
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)            
            .retrieve()                                                      
            .body(new ParameterizedTypeReference<>() {});
    response.put("token", token);
    <!-- API Call -->
    ```
  - Testing:
    - Curl:
      ```curl
      curl --location 'http://localhost:8080/proxy' \
      --header 'Cookie: JSESSIONID=8EC46E93DFBD10A5C4FB44DD80349792' \
      --header 'Authorization: Bearer eyJhbGciOi.....8lQ'
      ```
    - Response:
      ```json
      {
          "withDirectToken": {
              "message": "Welcome Home..!",
              "token": "eyJhbGciOi...<SAME_BEARER_TOKEN>...8lQ"
          },
          "withTokenAndAccessToken": {
              "message": "Welcome Home..!",
              "token": "eyJhbGciOi...<NEW_ACCESS_TOKEN>...Q3Urmg"
          }
      }
      ```
  - Hit API with token uri separate and using access token:
    - Creating token with token uri:
    ![ClientCredentialsAsSeparate](images/ClientCredentialsAsSeparate.png)
    - Copy access token and keep it as Bearer token and hit API:
    ![ProxyWithToken](images/ProxyWithToken.png)
    - Copy access token and send it in header:
    ![ProxyWithTokenInHeader](images/ProxyWithTokenInHeader.png)
  - Hit API with token uri as OAuth2.0 in same request:
    ![ProxyWithClientCredentials-1](images/ProxyWithClientCredentials1.png)
    ![ProxyWithClientCredentials-2](images/ProxyWithClientCredentials2.png)
    ![ProxyWithClientCredentials-3](images/ProxyWithClientCredentials3.png)
    ![ProxyWithClientCredentials-4](images/ProxyWithClientCredentials4.png)

- ### Including PKCE [Proof Key for Code Exchange] in authentication.
  - It is an extenstion to OAuth2.0 used to make authorization code flow more secure.
  - Flow:
    - **CLIENT** creates a random string called as **Code Verifier** [which will be saved in memory] and hashed it using SHA256 algorithm and is called as **Code challenge**
      - **Code Verifier** will be saved in memory and only **Code challenge** will be sent to server.
    - **CLIENT** will make an auth request to **AUTH_SERVER** with **Code challenge**.
    - **AUTH_SERVER** will show **Login Page** to **USER**.
    - **USER** login with Username and password.
    - **AUTH_SERVER** will redirect with Authorization code to **USER**.
    - **CLIENT** will send **TOKEN request** to **TOKEN_ENDPOINT** with **Authorization code** and **Code verifier**
      - This step is where the proof comes in. 
      - So code verifier is acting like a proof that client is only doing both auth request and now asking for token.
      - So the request is coming from the original client and none of the hackers have intercepted it.
      - On server side, verification can be done like:
        ```
        Verify SHA256(Code_verifier) == Code_challenge
        ```
        i.e token endpoint hashes the code verifier and checks if it matches the original code.
      - if it matches, this proves that request is legitimate and then **Access token** will be issued.
  - This is an improvement to authorization code flow because there you will have to store the client secret and all in frontend. Now in this, we don't need to do so and it is much secure.
  - Whenever, in front end apps, if OAuth2 flow is there, then this is recommended.
  - PKCE FLOW is
  ![PKCE_Flow_Chart](images/PKCE_Flow_Chart.png)
  - Key cloak setup is:
  ![KeyCloackConfig1](images/KeyCloackConfig1.png)
  ![KeyCloackConfig2](images/KeyCloackConfig2.png)
  ![KeyCloackConfig3](images/KeyCloackConfig3.png)
  - Dependencies needed are:
    - Web
    - OAuth2.0 Resource
  - Configuration setup:
    ```yaml
    spring:
      application:
        name: pkce

      security:
        oauth2:
          # Resource config
          resourceserver:
            jwt:
              issuer-uri: http://localhost:8443/realms/gomad  # spring will validate JWT tokens
    ```
  - Code setup:
    ```java
    <!-- Security Config -->
    @Configuration
    public class SecurityConfig {

        @Bean
        public SecurityFilterChain filterChain(HttpSecurity http) {
            return http
                    .authorizeHttpRequests(req -> req.anyRequest().authenticated())
                    .oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()))
                    .build();
        }
    }
    <!-- Security Config -->

    <!-- Controller -->
    @RestController
    public class HelloController {

        @GetMapping("/api/home")
        public ResponseEntity<Map<String, Object>> getHome(@AuthenticationPrincipal Jwt jwt){
            Map<String, Object> resp = new HashMap<>();
            resp.put("preferred_username", jwt.getClaimAsString("preferred_username"));
            resp.put("scope", jwt.getClaimAsString("scope"));
            resp.put("email", jwt.getClaimAsString("email"));
            resp.put("email_verified", jwt.getClaimAsString("email_verified"));
            return ResponseEntity.ok(resp);
        }
    }
    <!-- Controller -->
    ```
  - Now token which we get in authentication can have multiple values and you can cross-check in [jwt.io](https://www.jwt.io/).
    ![PKCE_JWT](images/PKCE_JWT.png)
  - Testing:
    ![PKCE0](images/PKCE0.png)
    ![PKCE1](images/PKCE1.png)
    ![PKCE2](images/PKCE2.png)
    ![PKCE3](images/PKCE3.png)
    ![PKCE4](images/PKCE4.png)
    ![PKCE5](images/PKCE5.png)
    ![PKCE6](images/PKCE6.png)
    ![PKCE6](images/PKCE6.png)
