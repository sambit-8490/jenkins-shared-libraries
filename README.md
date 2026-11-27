# Jenkins Shared Library - Practice Project (Step by Step)

Is project mein hum **shuru se** seekhenge ki Jenkins Shared Library kaise banate hain, aur **3 ya usse zyada alag repos** ko ek saath kaise use karte hain.

![Flow](flow.svg)

---

## 1. Shared Library kya hai? (1 minute mein)

Ek **common toolbox**. Build, test, deploy, notify jaise steps ek baar library mein likho, fir **har project** unhe ek line mein call kare.

**Bina library:** 10 projects x copy-paste code = change karna ho toh 10 jagah.
**Library ke saath:** 1 jagah change = sab projects update.

---

## 2. Architecture (Real company jaisa)

```mermaid
flowchart LR
    subgraph LIBS["GitHub - Shared Library Repos"]
        B["build-lib<br/>vars/buildApp.groovy"]
        T["test-lib<br/>vars/runTests.groovy"]
        D["deploy-lib<br/>vars/deployApp.groovy"]
        N["notify-lib<br/>vars/notifySlack.groovy"]
    end

    J["Jenkins<br/>Global Pipeline Libraries"]

    subgraph APPS["Application Repos"]
        A1["payment-service<br/>Jenkinsfile"]
        A2["user-service<br/>Jenkinsfile"]
        A3["order-service<br/>Jenkinsfile"]
    end

    B --> J
    T --> J
    D --> J
    N --> J
    J --> A1
    J --> A2
    J --> A3
```

### Pipeline ka flow

```mermaid
sequenceDiagram
    participant Dev as Developer
    participant App as App Repo
    participant Jenkins
    participant Lib as Library Repos
    Dev->>App: git push
    App->>Jenkins: Build trigger
    Jenkins->>Lib: @Library load (build-lib, test-lib, deploy-lib, notify-lib)
    Lib-->>Jenkins: Groovy code
    Jenkins->>Jenkins: buildApp() -> runTests() -> deployApp()
    Jenkins->>Dev: notifySlack("Success")
```

---

## 3. Requirements

- Docker (Jenkins chalane ke liye)
- GitHub account
- Git installed

---

## 4. Step 1 - Jenkins start karo (Docker)

```bash
docker run -d -p 8080:8080 -p 50000:50000 \
  --name jenkins \
  -v jenkins_home:/var/jenkins_home \
  jenkins/jenkins:lts
```

Browser: `http://localhost:8080`

Admin password:
```bash
docker exec jenkins cat /var/jenkins_home/secrets/initialAdminPassword
```

**Install suggested plugins** dabao, fir admin user banao.

---

## 5. Step 2 - Library repos banao

### Option A: Ek hi repo (sabse aasan, shuruaat ke liye)

Repo: `my-test-shared`

```
my-test-shared/
└── vars/
    ├── buildApp.groovy
    ├── runTests.groovy
    ├── deployApp.groovy
    └── notifySlack.groovy
```

### Option B: 4 alag repos (real-world)

| Repo | File |
|---|---|
| `build-lib` | `vars/buildApp.groovy` |
| `test-lib` | `vars/runTests.groovy` |
| `deploy-lib` | `vars/deployApp.groovy` |
| `notify-lib` | `vars/notifySlack.groovy` |

> Har repo ki branch ka naam **main** rakho.

### Library files ka code

**vars/buildApp.groovy**
```groovy
def call(String appName) {
    echo "=== BUILD: ${appName} ==="
    echo "mvn clean package chal raha hai..."
}
```

**vars/runTests.groovy**
```groovy
def call(String appName) {
    echo "=== TEST: ${appName} ==="
    echo "Unit tests pass ho gaye"
}
```

**vars/deployApp.groovy**
```groovy
def call(String appName, String targetEnv = 'dev') {
    echo "=== DEPLOY: ${appName} -> ${targetEnv} ==="
}
```

**vars/notifySlack.groovy**
```groovy
def call(String message) {
    echo "=== NOTIFY: ${message} ==="
}
```

> Dhyan: parameter ka naam `env` mat rakho, woh Jenkins ke `env` object se clash karta hai. Isliye `targetEnv` use kiya.

Git se push karna:
```bash
git init
git add .
git commit -m "first commit"
git branch -M main
git remote add origin https://github.com/<username>/<repo>.git
git push -u origin main
```

---

## 6. Step 3 - Jenkins mein libraries register karo

**Manage Jenkins -> System -> Global Trusted Pipeline Libraries -> Add**

### Option A (1 library)

| Field | Value |
|---|---|
| Name | `my-test-shared` |
| Default version | `main` **(zaroor bharo)** |
| Allow default version to be overridden | tick |
| Retrieval method | Modern SCM |
| Source | Git |
| Project Repository | `https://github.com/<username>/my-test-shared.git` |
| Credentials | none (public repo) |

### Option B (4 libraries) - **Add** button 4 baar dabao

| Name | Default version | Repository |
|---|---|---|
| `build-lib` | `main` | `.../build-lib.git` |
| `test-lib` | `main` | `.../test-lib.git` |
| `deploy-lib` | `main` | `.../deploy-lib.git` |
| `notify-lib` | `main` | `.../notify-lib.git` |

Neeche **Save**.

> Private repo ho toh GitHub **Personal Access Token** banao aur Jenkins Credentials mein **Username = GitHub username, Password = token** daalo. GitHub password ab kaam nahi karta.

---

## 7. Step 4 - Jenkinsfile likho

### Option A

```groovy
@Library('my-test-shared') _

pipeline {
    agent any
    stages {
        stage('Build')  { steps { buildApp('payment-service') } }
        stage('Test')   { steps { runTests('payment-service') } }
        stage('Deploy') { steps { deployApp('payment-service', 'dev') } }
    }
    post {
        success { notifySlack('Pipeline pass') }
        failure { notifySlack('Pipeline fail') }
    }
}
```

### Option B (4 libraries ek saath)

```groovy
@Library(['build-lib', 'test-lib', 'deploy-lib', 'notify-lib']) _

pipeline {
    agent any
    stages {
        stage('Build')  { steps { buildApp('payment-service') } }
        stage('Test')   { steps { runTests('payment-service') } }
        stage('Deploy') { steps { deployApp('payment-service', 'dev') } }
    }
    post {
        success { notifySlack('Pipeline pass') }
        failure { notifySlack('Pipeline fail') }
    }
}
```

Kisi library ka alag version chahiye toh:
```groovy
@Library(['build-lib@v1.0', 'test-lib@main', 'deploy-lib@v2.1', 'notify-lib']) _
```

---

## 8. Step 5 - Pipeline job banao aur chalao

1. **New Item** -> naam `payment-service` -> **Pipeline** -> OK
2. **Pipeline script** mein upar wala Jenkinsfile paste karo
3. **Save** -> **Build Now**
4. **Console Output** kholo

Expected output:
```
=== BUILD: payment-service ===
=== TEST: payment-service ===
=== DEPLOY: payment-service -> dev ===
=== NOTIFY: Pipeline pass ===
Finished: SUCCESS
```

---

## 9. Level 2 - Poora pipeline template (Jenkinsfile 3 line ka)

Library mein `vars/standardPipeline.groovy`:

```groovy
def call(Map config) {
    pipeline {
        agent any
        stages {
            stage('Build')  { steps { buildApp(config.appName) } }
            stage('Test')   { steps { runTests(config.appName) } }
            stage('Deploy') { steps { deployApp(config.appName, config.targetEnv) } }
        }
        post {
            success { notifySlack("${config.appName} deployed") }
        }
    }
}
```

Ab har app ka Jenkinsfile:
```groovy
@Library(['build-lib', 'test-lib', 'deploy-lib', 'notify-lib', 'pipeline-lib']) _
standardPipeline(appName: 'user-service', targetEnv: 'dev')
```

---

## 10. Level 3 - `src/` folder mein class

```
build-lib/
├── vars/buildApp.groovy
└── src/org/company/Utils.groovy
```

**src/org/company/Utils.groovy**
```groovy
package org.company

class Utils implements Serializable {
    static String version(String appName) {
        return "${appName}-1.0.0"
    }
}
```

**vars/buildApp.groovy**
```groovy
import org.company.Utils

def call(String appName) {
    echo "Building ${Utils.version(appName)}"
}
```

---

## 11. Common errors aur solution

| Error | Kaaran | Solution |
|---|---|---|
| `No version specified for library` | Default version khali | Default version mein `main` likho |
| `Library not found` | Name mismatch | Jenkins aur `@Library` mein same naam |
| `Could not find any definition of library` | Branch ka naam galat | GitHub par `main` ya `master` check karo |
| `Authentication failed` | Password use kiya | Personal Access Token use karo |
| `No such DSL method 'buildApp'` | File `vars/` ke bahar hai ya naam galat | `vars/buildApp.groovy` check karo |
| Step ka naam clash | 2 libraries mein same file name | Har step ka unique naam rakho |

---

## 12. Cheat sheet

| Folder | Kaam |
|---|---|
| `vars/` | Pipeline steps (jo seedha call hote hain) |
| `src/` | Groovy classes (complex logic) |
| `resources/` | Static files (`libraryResource` se load) |

```groovy
@Library('lib')              _   // default version
@Library('lib@v1.0')         _   // specific tag
@Library(['a', 'b', 'c'])    _   // multiple libraries
```

## Practice ideas

- [ ] Option A chalao
- [ ] Option B (4 repos) chalao
- [ ] `v1.0` tag banao aur use karo
- [ ] `standardPipeline` banao
- [ ] `src/` class banao
- [ ] Real `sh 'mvn package'` ya `docker build` add karo
