**RELAZIONE** **PROGETTO** **LABORATORIO** **III**

> **Giovanni** **Del** **Bianco**
>
> **Numero** **di** **matricola:** **636115**

Il progetto denominato **Hotelier** prevede la creazione di
un’applicazione Client-Server in Java, capace di visualizzare vari hotel
e le relative recensioni. L’applicazione permette agli utenti di
registrarsi ed effettuare il log-in per aggiungere recensioni.

Il progetto è suddiviso in quattro file principali:

> 1\. **server-config.json**: contiene la configurazione del server,
> inclusi porta, indirizzo Multicast, porta Multicast, numero massimo di
> client che possono collegarsi simultaneamente e il delay tra un
> aggiornamento del ranking e quello successivo.
>
> 2\. **client-config.json**: contiene la configurazione del client,
> inclusi porta, porta Multicast, IP dell’host e indirizzo Multicast.
>
> 3\. **HotelierServerMain.java**: contiene l’implementazione del
> server.
>
> 4\. **HotelierCustomerClient.java**: contiene l’implementazione del
> client.

La classe principale **HotelierServerMain** include variabili,
sottoclassi e metodi, tra cui:

> • **saveHoteldataTojson**: Questa funzione prende come parametro un
> oggetto **HotelInfo** (che contiene tutte le informazioni relative a
> un hotel) e consente di salvare i dati di un hotel in un file JSON. Se
> l’hotel è già presente, lo rimuove e lo reinserisce nella sua versione
> aggiornata, evitando problemi di consistenza dei dati.
>
> • **ReadConfigServer**: Classe che legge i dati di configurazione dal
> file **server-config.json**. Se il file non esiste, la funzione
> termina immediatamente; altrimenti, estrae i valori dal file.
>
> • **loadHotelDataFromJson**: Funzione che carica i dati degli hotel
> precedentemente salvati dal file **Hotels.json**. Per ogni hotel,
> estrae tutti i suoi attributi (come nome, città, descrizione, ecc.),
> crea un nuovo oggetto **HotelInfo** con questi attributi e lo aggiunge
> alla mappa **hotelDataMap**, utilizzando un hash del nome e della
> città dell’hotel come chiave.
>
> • **loadUtenteDataFromJson**: Funzione che carica i dati degli utenti
> precedentemente salvati dal file **utenti.json**. Crea un nuovo
> oggetto **UtenteInfo** con gli attributi dell’utente e lo aggiunge
> alla mappa **utenteDataMap**, utilizzando l’username come chiave.
>
> • **saveUtenteDataToJson**: Esegue l’operazione inversa, prendendo
> come parametro un oggetto **UtenteInfo** e salvando i dati dell’utente
> nel file **utenti.json**.
>
> 1
>
> • **addHotel** e **addUtente**: Metodi utilizzati per aggiungere o
> aggiornare hotel e utenti nelle rispettive **HashMap** e salvare i
> dati nei file JSON.

Una volta entrati nel **main**, si inizializzano tre **HashMap** vuote:
una per gli hotel, una per gli utenti e una per le città.
Successivamente, si legge il file **Hotels.json** e si analizza il
contenuto in un **JSONArray**. Si caricano i datidi configurazione del
server, deglihotel edegliutenti. Per ogni oggetto contenuto nel
**hotelArray**, si estraggono i dettagli, si crea un nuovo oggetto
**HotelInfo** e lo si aggiunge sia alla **hotelDataMap** che alla
**cityDataMap**.

Si crea un thread per gestire l’aggiornamento del ranking delle città,
eseguito a intervalli regolari. Inoltre, si crea un **ServerSocket** che
ascolta le connessioni in entrata sulla porta specificata. Per ogni
connessioneaccettata,si avvia un nuovo **GestoreUtente**in un pool di
thread con dimensionemassima di **maxUtenti** **(20)**.

Il metodo **tohashCode**prendecome parametri il nome dell’hotel e la
corrispondente città, restituendo un valore hash univoco per la
combinazione nome+città. Utilizziamo questo metodo per generare una
chiave univoca per ogni hotel, che verrà utilizzata per recuperare e
memorizzare i dati dell’hotel in una **HashMap**.

La classe statica **HotelInfo** rappresenta le informazioni relative a
un hotel, come id, descrizione, nome, città, telefono, servizi e
recensioni. Il costruttore utilizza id, nome, città, servizi e
recensioni per inizializzare i campi corrispondenti dell’oggetto
**HotelInfo**, mentre la **reviewsMap** viene inizializzata come una
nuova **HashMap** sincronizzata che conterrà le recensioni dell’hotel,
con i nomi utente come chiavi e gli oggetti **Review** come valori. Il
metodo **loadReviewFromJson** viene chiamato per caricare le recensioni
dell’hotel da un file JSON e aggiungerle alla **reviewsMap**.

Di seguito al costruttore, troviamo vari metodi getter della classe:

> • **getid()**: Restituisce l’ID dell’hotel.
>
> • **getNome()**: Restituisce il nome dell’hotel.
>
> • **getCittà()**: Restituisce la città in cui si trova l’hotel.
>
> • **getPhone()**: Restituisce il numero di telefono dell’hotel.
>
> • **getDescription()**: Restituisce la descrizione dell’hotel.
>
> • **getServices()**: Restituisce i servizi offerti dall’hotel.
>
> • **getAvgScore()**: Calcola e restituisce il punteggio medio
> dell’hotel. Se non ci sono recensioni, restituisce 0.
>
> • **getLocalRanking()**: Restituisce il ranking locale dell’hotel.
>
> • **getAvgPosizioneScore()**, **getAvgPuliziaScore()**,
> **getAvgPrezzoScore()**, **getAvgServizioScore()**: Calcolano e
> restituiscono il punteggio medio dell’hotel in una categoria
> specifica. Se non ci sono recensioni, restituiscono 0.
>
> 2
>
> • **getReviews()**: Restituisce il numero di recensioni dell’hotel.

Il metodo **updatelocalRanking** prende un intero come parametro e
aggiorna il ranking locale dell’hotel se il nuovo ranking è diverso da
quello precedentemente salvato. Dopo averlo aggiornato, chiama
**addHotel(this)** per aggiungere i dati dell’hotel sia nella
**HashMap** **hotelDataMap** che nel file JSON, garantendo
un’archiviazione persistente dei dati.

Il metodo **addReview** prende come parametri il nome utente e cinque
punteggi di recensione. Controlla se la mappa delle recensioni contiene
una recensione dell’utente passato come parametro e aggiunge o aggiorna
una recensione all’hotel chiamando il metodo **aggiungiReview**, che
prende come parametro un oggetto **Review** e aggiunge quella recensione
all’hotel, inserendola nella **reviewsMap** e salvandola nel file JSON
con il metodo **saveReviewFromJson(review)**.

Il metodo **DaysPassed** prende come parametro un oggetto **LocalDate**,
calcola e restituisce il numero di giorni trascorsi dalla data fornita
alla data corrente. Questo metodo è utile per verificare che tra una
recensione e l’altra di un utente sia passato almeno un giorno.

Il metodo **getRating** calcola e restituisce il punteggio di
valutazione complessivo dell’hotel. Itera su ogni recensione, calcolando
un punteggio basato sui punteggi globali e specifici. Inoltre, valuta
l’attualità della recensione in base al numero di recensioni per pesare
il punteggio, aggiusta il punteggio in base alla sua attualità e lo
somma al totale dei punteggi, infine aggiusta il punteggio finale in
base al numero di recensioni.

Il metodo **loadReviewFromJson** consente di caricare le recensioni di
un hotel da un file JSON. Crea un file per l’hotel corrente, legge il
file e utilizza un **JSONParser** per analizzare il contenuto del file
in un **JSONArray**. Itera sulle recensioni, estraendone il contenuto,
crea un nuovo oggetto **Review** e aggiunge la nuova recensione alla
**reviewsMap** dell’hotel.

Il metodo **saveReviewToJson** prende come parametro un oggetto
**Review** e salva quella recensione nel file JSON delle recensioni
dell’hotel. Prima controlla se esiste già una recensione di
quell’utente; in tal caso, rimuove la recensione dal file. Crea un nuovo
**JSONObject**, vi aggiunge i dettagli della recensione, lo inserisce
nell’array JSON e scrive l’array nel file con un **FileWriter**.

La classe **Review** definisce le recensioni lasciate da un utente a un
hotel. I campi indicano l’username dell’utente, i vari punteggi delle
recensioni, l’attualità della recensione e la data. Il costruttore
prende i campicome parametri einizializzai campidell’oggetto **Review**.
I metodi getter restituiscono i valori dei rispettivi campi dell’oggetto
**Review**.

La classe **UtenteInfo** definisce le informazioni relative a un utente.
I campi indicano username, password, badge (oggetto che rappresenta il
livello di contribuzione dell’utente basato sul numero di recensioni
lasciate) e reviews (il numero di recensioni). Il costruttore prende i
parametri e inizializza i campi dell’oggetto **UtenteInfo** con quei
valori. I metodi getter restituiscono i valori dei campi dell’oggetto e
il metodo **addReview** tiene traccia del numero di recensioni per
aggiornare il badge dell’utente.

La classe **ThreadAggiornamentoRanking** implementa l’interfaccia
**Runnable** ed è un thread che gestisce l’aggiornamento del ranking
locale degli hotel per tutte le città. Al suo interno, contiene una
mappa **localRankings** che associa il nome di una città a una lista di
oggetti **HotelInfo** (ogni **HotelInfo** rappresenta un hotel
appartenente a quella città). **group** è un oggetto **InetAddress** che

> 3

rappresenta l’indirizzo IP del gruppo Multicast a cui il socket si
unirà, e **MulticastSocket** viene utilizzato per inviare pacchetti di
dati a un gruppo di destinatari.

Il costruttore inizializza **localRankings** come una nuova mappa vuota
e tenta di creare un **InetAddress** dal **multicastAddress** e un nuovo
**MulticastSocket**, poi si unisce al gruppo Multicast. Il metodo
**run** viene eseguito quando il thread viene avviato, ordina la lista
di hotel per ogni città in base al loro punteggio in ordine decrescente,
poi per ogni hotel aggiorna la sua posizione nella classifica locale. Se
l’hotel passa in prima posizione, invia un pacchetto di dati Multicast
con il nome dell’hotel e della città.

Il metodo **addHotel** prende come parametri la città e l’hotel,
aggiungendo un nuovo hotel alla lista della città specifica. Se la città
non esiste, crea una nuova lista vuota per quella città.

Il metodo **getSize** prende come parametro il nome di una città e
restituisce il numero di hotel nella lista specificata.

La classe **GestoreUtente** implementa anch’essa l’interfaccia
**Runnable** ed ha il compito di gestire le richieste degli utenti
connessi al server. La classe ha cinque campi:

> • **socket**: un oggetto che rappresenta la connessione al client.
>
> • **in**: uno scanner utilizzato per leggere i dati in ingresso dal
> client.
>
> • **out**: un **PrintWriter** utilizzato per inviare dati al client.
>
> • **username**: stringa che rappresenta il nome utente connesso.
>
> • **patterns**: un oggetto **Pattern** che rappresenta un’espressione
> utilizzata per analizzare i comandi dell’utente.

Il costruttore prende come parametro un socket, inizializza i campi di
**GestoreUtente** e crea un nuovo pattern con un’espressione regolare
che corrisponde ai comandi dell’utente.

Il metodo **run** stampa un messaggio sulla console per indicare che un
nuovo utente si è connesso, inizializza gli stream di input e output,
creando uno scanner per leggere i dati in ingresso e il **PrintWriter**
per inviare dati al client. Poi entra in un **while(true)** in cui
esegue i comandi del client chiamando il metodo **esegui_comandi**.

Il metodo **login** prende come parametri username e password e gestisce
il processo di accesso di un utente. Controlla se l’utente esiste nella
**utenteDataMap** (in caso contrario, invia un messaggio al client). Se
l’utente esiste, verifica che la password inserita corrisponda a quella
nella **utenteDataMap**. Se la password è corretta, imposta il campo
username dell’oggetto **GestoreUtente** al nome utente e invia un
messaggio di successo al client.

Il metodo **register** prende come parametri un username e una password
e gestisce il processo di registrazione di un nuovo utente. Controlla se
l’username è già presente nella **utenteDataMap** e, se l’utente non
esiste, crea un nuovo oggetto **UtenteInfo** con il nome utente, la
password, il badge (impostato come recensore) eil numero di recensioni.
Successivamente, chiama il metodo **addUtente** per aggiungere il nuovo
utente alla **utenteDataMap** e al file JSON, poi invia un messaggio al
client per confermare che la registrazione è avvenuta con successo.

> 4

Il metodo **HotelData_toString** prende come parametro un oggetto
**HotelInfo** e converte i dati in una stringa inserendoli in **res**.
Controlla se l’hotel ha delle recensioni e, in caso positivo, aggiunge
il numero di recensioni, il punteggio medio e i punteggi medi alla
stringa **res**. Infine, restituisce la stringa **res**.

Il metodo **serviziToString** prendecome parametro un array di servizi
elo convertein un’unicastringa grazie a uno **StringBuilder**
(**risultato**). Aggiunge il primo servizio, se esiste, a **risultato**
e poi itera sui servizi restanti, aggiungendoli a **risultato** separati
da una virgola. Infine, restituisce la stringa dei servizi.

Il metodo **searchHotel** prende come parametri il nome dell’hotel e la
città e gestisce la ricerca di un hotel specifico. Chiama il metodo
**toHashCode** con il nome dell’hotel e la città per trovare l’HashCode
univoco, dopodiché utilizza l’HashCode per cercare l’hotel nella mappa
degli hotel (**HotelDataMap**). Se la ricerca va a buon fine, con il
metodo **HotelData_toString(hotelInfo)** converte tutti i dati
dell’hotel in una stringa e la invia al client.

Il metodo **searchAllHotels** prende una città come parametro e
restituisce tutti gli hotel di quella città. Controlla se la città
esiste in **cityDataMap**; se non esiste, invia un messaggio di errore
al client. Altrimenti, recupera la dimensione del ranking locale di
quella città (per vedere quanti hotel ci sono) e crea un array di
stringhe di quella dimensione. Poi itera su tutti gli hotel nella
**hotelDataMap** e controlla se la città di quell’hotel corrisponde alla
città specificata. Se sì, con il metodo **HotelData_toString** converte
i dati dell’hotel in una stringa e lo aggiunge nell’array **lines**
nella posizione del suo ranking locale. Infine, concatena tutte le
stringhe dell’array in una singola stringa (**line**) e la invia al
client.

Il metodo **insertReview** prende come parametri il nome dell’hotel, la
città e cinque punteggi di recensione. Calcola l’HashCode con il nome e
la città, tramite l’HashCode cerca l’hotel nella **hotelDataMap** e, se
l’hotel esiste, chiama il metodo **addReview** dell’hotel con il nome e
i punteggi inseriti. Restituisce un booleano per indicare se
l’operazione è andata a buon fine o meno. Successivamente, recupera le
informazioni dell’utente dalla **utenteDataMap** e chiama il metodo
**addReview** per incrementare il numero di recensioni lasciate
dall’utente. Infine, in base al valore di flag, invia un messaggio di
successo o fallimento al client.

Il metodo **showMyBadges** recupera le informazioni dell’utente corrente
dalla **utenteDataMap** e utilizza il metodo **getBadge** per ottenere
il badge dell’utente e il metodo **name** per ottenere il nome del
badge. Infine, invia queste informazioni al client tramite un
**PrintWriter** **out**.

Il metodo **esegui_comandi** gestisce l’esecuzione dei comandi ricevuti
dal client. Legge una linea di input dal client utilizzando lo scanner
**in**, utilizza un matcher per analizzare la linea di input in base
all’espressione regolare memorizzata in **patterns**. Se l’input
corrisponde a uno dei possibili comandi, viene eseguito grazie allo
switch presente nel metodo.

Questi erano i metodi e le classi del server della nostra applicazione.

Adesso analizziamo la classe **HotelierCustomerClientMain**, la classe
principale del client che gestisce tutte le interazioni con il server.

> 5

Ho definito un enum **Status** per tenere traccia dello stato corrente
di un utente. Successivamente, inizializzo alcune variabili statiche per
tenere traccia dello stato corrente dell’applicazione, memorizzare
l’hostname e la porta del server a cui il client si connetterà, uno
scanner per leggere l’input dalla console, un socket per la connessione
al server, un **BufferReader** in e un **PrintWriter** out per leggere e
scrivere dati dal/verso il socket, il **multicastAddress** e la
**MulticastPort** per memorizzare indirizzo e porta Multicast per la
ricezione di notifiche, un thread **notificationThread** per gestire la
ricezione di notifiche e infine una **notificationMap** utilizzata per
memorizzare le notifiche ricevute.

Il metodo **readConfigClient** legge la configurazione del client da un
file JSON come stringa, poi lo analizza come un **JSONObject**.

Unavoltaentrati nel **main**, vienechiamato il metodo
**readConfigClient** per leggerela configurazione del client. Viene
creato un nuovo socket per connettersi al server utilizzando i dati
ricavati da **readConfigClient**, vengono creati il **BufferReader** e
il **PrintWriter**, viene creato un **notificationThread** e vengono
stampati messaggi di benvenuto e delle istruzioni per l’utente. Una
volta fatto ciò, si entra in un **while(true)** in cui, a seconda dello
stato corrente, si chiama il metodo **faseLoginUtente** o il metodo
**home**.

Il metodo **faseLoginUtente** gestisce l’interazione con l’utente
durante la fase di login o registrazione, chiamando i metodi **login** e
**register**. Consente anche di visualizzare le operazioni che un utente
può fare quando non è loggato (cercare un hotel o tutti gli hotel). Per
le restanti operazioni, stamperà un messaggio di errore poiché per
essere effettuate l’utente deve essere loggato.

Il metodo **home** gestisce l’interazione con l’utente una volta
effettuato il login. In particolare, rispetto alla fase
**faseLoginUtente**, consente di aggiungere recensioni, visualizzare il
proprio badge, visualizzare l’hotel con il ranking più alto ed eseguire
il logout.

Il metodo **login** invia una richiesta di login al server con il nome
utente e la password forniti. Se la risposta inizia con “operazione
effettuata con successo”, cambia lo status in **Status.home**, stampa la
risposta del server e le operazioni che ora l’utente può eseguire.
Altrimenti, se la risposta inizia con “errore”, esce dal ciclo e avvia
il **notificationThread** per ricevere notifiche.

Il metodo **register** gestisce il processo di registrazione
dell’utente. Invia una richiesta al server con il nome utente e la
password. Il server farà tutti i controlli precedentemente descritti e
successivamente il metodo legge la risposta del server e la stampa.

Il metodo **logout** cambia lo status da **home** a
**FaseDiLogin_registrazione** e stampa un messaggio che informa l’utente
di non essere più loggato.

Il metodo **searchHotel** gestisce il processo di ricerca di un hotel.
Chiede all’utente di inserire il nome dell’hotel e la città in cui si
trova, successivamente invia una richiesta di ricerca al server con i
dati forniti dall’utente. Se la risposta inizia con “errore”, chiede
all’utente di riprovare; altrimenti, restituisce i dati dell’hotel
separati da “;”.

Il metodo **searchAllHotels** gestisce il processo di ricerca di tutti
gli hotel di una città specificata dall’utente, inviando una richiesta
di ricerca di tutti gli hotel nella città in questione al server. Se la
risposta del server inizia con “errore”, stampa la risposta e chiede di
riprovare; altrimenti, separa i dati degli hotel e li stampa.

> 6

Il metodo **insertReview** consente di aggiungere una recensione a un
hotel. Chiede all’utente di inserire il nome dell’hotel, la città di
appartenenza e cinque valutazioni (globale, posizione, pulizia, prezzo,
servizio). Dopo aver effettuato una serie di controlli sui dati inseriti
(i valori delle valutazioni devono essere compresi tra 0 e 5), chiede al
server di aggiungere la recensione per quell’hotel chiamando un servizio
remoto **insertReview** tramite **out.println**. Dopodiché, la risposta
del servizio remoto viene letta e stampata a schermo; in caso di errore,
si chiede di riprovare.

Il metodo **showMyBadges** gestisce il processo di visualizzazione del
badge dell’utente, inviando una richiesta al server per recuperare il
badge. Dopodiché, legge la risposta e la stampa.

Il metodo **showFirstRanked** gestisceil processo di visualizzazione del
primo hotel nel ranking locale di una città passata come input
dall’utente. Se l’utente inserisce “All”, itera su tutte le città nella
mappa delle notifiche e stampa il nome dell’hotel che è primo nel
ranking locale per ogni città; altrimenti, restituisce solamente il
primo hotel nel ranking di quella città.

La classe **NotificationThread** estende la classe **Thread**,
permettendo di eseguire il metodo **run** in un thread separato,
utilizzato per ricevere notifiche multicast. Crea un **MulticastSocket**
sulla porta multicast specificata, ottiene l’indirizzo multicast e il
socket si unisce a questo gruppo. Viene creato un buffer di byte per
ricevere i pacchetti di dati e poi entra in un ciclo che continua finché
lo stato è **Status.home**. In questo ciclo, riceve un pacchetto di dati
dal Multicast socket, li converte in una stringa e la divide in parti
utilizzando “;”.

Questo era il file per la gestione del client.

Implementato in questo modo, consente all’utente di effettuare poche ma
semplici operazioni senza lasciare spazio a errate interpretazioni:

> • Inserendo **“man”** sulla linea di comando si ottiene una lista
> delle operazioni da eseguire.
>
> • Inserendo **“Q”** si esce in qualsiasi momento.
>
> • Inserendo **“login”** si passa alla fase di login.
>
> • Inserendo **“register”** si passa alla fase di registrazione di un
> nuovo utente.
>
> • Inserendo **“searchHotel”** si cerca un determinato hotel in una
> città.
>
> • Inserendo **“searchAllHotels”** si cercano tutti gli hotel presenti
> in quella città.
>
> • Inserendo **“insertReview”** si aggiunge una recensione a un hotel.
>
> • Inserendo **“showMyBadges”** si visualizza il proprio badge.
>
> • Inserendo **“logout”** si effettua il logout.
>
> • Inserendo **“showFirstRanked”** si visualizza l’hotel con il ranking
> più alto in quella città.

Per implementare il progetto ho utilizzato diverse librerie, tra cui:

> 7
>
> • **java.io.IOException** e **java.io.FileNotFoundException** per
> gestire le eccezioni di input/output che possono verificarsi durante
> la lettura/scrittura di un file.
>
> • **java.io.PrintWriter** e **java.io.FileWriter** per scrivere testo
> su file.
>
> • **java.net.ServerSocket** e **java.net.Socket**per creareserver
> socket che aspettano connessioni dai client e per creare socket
> client.
>
> • **java.util.Scanner** per leggere l’input dell’utente.
>
> • **java.util.Concurrent.\*** e **java.util.\*** che contengono
> utility per la programmazione concorrente in Java e le classi
> fondamentali per la gestione delle collezioni dati.
>
> • **java.util.regex.Pattern** e **java.util.regex.Matcher** per
> definire e cercare pattern nelle stringhe utilizzando espressioni
> regolari.
>
> • **java.nio.file.Paths**, **java.nio.file.Files** e
> **java.nio.file.\*** per la gestione dei file, dei file system e dei
> canali.
>
> • **org.json.simple.JSONArray**, **org.json.simple.JSONObject**,
> **org.json.simple.parser.JSONParser** e
> **org.json.simple.parser.ParserException** fanno parte della libreria
> json-simple e vengono utilizzate per il parsing e la manipolazione dei
> dati JSON in Java.
>
> • **java.io.FileReader** per leggere dati da un file.
>
> • **java.net.InetAddress**, **java.net.MulticastSocket** e
> **java.net.DatagramPacket** per la gestione delle connessioni di rete
> e per l’invio e la ricezione di pacchetti di dati.
>
> • **java.time.LocalDate**, **java.time.temporal.ChronoUnit** e
> **java.time.format.DateTimeFormatter** per la gestione delle date e
> del tempo.
>
> • **java.net.\*** include classi per implementare protocolli come TCP
> e UDP.
>
> • **java.io.\***perfornirel’input di flussidi dati,
> lettura/scritturadi fileeserializzazione deglioggetti.

Strutture dati utilizzate:

Lato Server:

> • **Map\<Integer,** **HotelInfo\>** **hotelDataMap**: Un HashMap che
> associa un ID intero a un oggetto HotelInfo contenente i dati degli
> hotel.
>
> • **Map\<String,** **UtenteInfo\>** **utenteDataMap**: Un HashMap che
> associa il nome utente a un oggetto UtenteInfo contenente i dati degli
> utenti.
>
> • **Map\<String,** **ThreadAggiornamentoRanking\>** **cityDataMap**:
> Un HashMap che associa il nome di una città a un oggetto
> ThreadAggiornamentoRanking per gestire l’aggiornamento del ranking
> delle città.
>
> 8
>
> • **Map\<String,** **Review\>** **reviewsMap**: Un HashMap
> sincronizzato che associa il nome utente a un oggetto Review che
> contiene le recensioni degli hotel.
>
> • **HashMap\<String,** **ArrayList\<HotelInfo\>\>** **localRankings**:
> Un HashMap che associa il nome di una città a un ArrayList di oggetti
> HotelInfo, per mantenere il ranking locale degli hotel.
>
> • **ArrayList**: Utilizzate per memorizzare elementi dinamicamente.
>
> • **JSONArray**: Utilizzati per memorizzare dati JSON in formato di
> array.
>
> • **JSONObject**: Utilizzati per rappresentare e manipolare dati JSON
> in formato di oggetto.

Lato Client:

> • **Map\<String,** **String\>** **notificationMap**: Un HashMap
> utilizzato per memorizzare le notifiche.

Conclusione:

Ho sviluppato un’applicazione Client-Server in Java che gestisce
efficacemente la visualizzazione di hotel e le relative recensioni.
L’implementazione di file di configurazione JSON, classi dedicate e
metodi strutturati ha permesso di creare una piattaforma intuitiva per
gli utenti. L’architettura del sistema, suddivisa in componenti chiari e
ben definiti, ha facilitato la gestione dei dati degli hotel e degli
utenti, garantendo al contempo la consistenza e l’affidabilità delle
informazioni. L’uso di HashMap sincronizzate e la gestione delle
recensioni tramite file JSON hanno contribuito a creare un ambiente
sicuro per la memorizzazione e l’aggiornamento dei dati.

Ho anche evidenziato l’importanza di un’interfaccia utente semplice e di
un sistema di ranking dinamico, che insieme forniscono un valore
aggiunto all’esperienza dell’utente. Il thread di aggiornamento del
ranking e la comunicazione Multicast sono stati implementati con
successo, dimostrando la scalabilità e l’efficienza del sistema.

> 9
