package client;

import java.io.IOException;
import java.net.*;
import java.util.*;
import java.io.*;
import java.net.DatagramPacket;
import java.net.InetAddress;
import java.net.MulticastSocket;
import java.nio.file.*;
import org.json.simple.*;
import org.json.simple.parser.JSONParser;

//per tracciare lo stato corrente ddell'utente
enum Status {
    FaseDiLogin_Registrazione,
    Home
}
//classe principale del client
public class HotelierCustomerClientMain {
   	public static Status status = Status.FaseDiLogin_Registrazione;//inizializzo lo stato
   	
	public static String hostname;//variabile per memorizzare lhost server
	public static int port;//var per porta server
   	private static Scanner scanner = new Scanner(System.in);//scanner per leggere l'input da tastiera
	private static Socket socket;//socket per connessione al server
	private static BufferedReader in;// leggo dal server
	private static PrintWriter out;//scrivo verso server
	private static String multicastAddress;//indirizzo multicast
    private static int multicastPort;//porta multicast
    private static NotificationThread notificationThread;//thread per gestire notifiche
	private static Map<String,String> notificationMap = new HashMap<>();//mappa per memorizzare notifiche
//leggo file configutazione
    public static void readConfigClient() {
        try {
            if(!Files.exists(Paths.get("client-config.json"))) return;
            String content = new String(Files.readAllBytes(Paths.get("client-config.json")));
            if (!content.trim().isEmpty()){
                JSONParser jsonParser = new JSONParser();
                JSONObject jsonObj = (JSONObject) jsonParser.parse(content);

                port = ((Long) jsonObj.get("port")).intValue();
                hostname = ((String) jsonObj.get("hostname"));
                multicastPort = ((Long) jsonObj.get("multicastPort")).intValue();
                multicastAddress = ((String) jsonObj.get("multicastAddress"));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

	public static void main(String[] args) {
		try {
            readConfigClient();//leggo configutazione client
			socket = new Socket(hostname, port);//creo socket per connettermi al server
			in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
			out = new PrintWriter(socket.getOutputStream(), true);
        	notificationThread = new NotificationThread();
            System.out.println("\nBenvenuto in HOTELIER! \n scrivi 'man' sulla linea di comando per vedere i possibili comandi da eseguire.\n scrivi 'man' seguito dal comando per informazioni su di esso");
            System.out.println("\nnon hai ancora eseguito il login, puoi eseguire le seguenti operazioni scrivendole sulla linea di comando: \n -login \n -register \n -searchHotel \n -searchAllHotels");
			while (true) {//enttro nel loop per eseguire le operazioni in base allo stato loggato /non loggato
                switch(status){
                    case FaseDiLogin_Registrazione:
                        faseLoginUtente();
                        break;
                    case Home:
                        home();
                        break;
                    default:
                        break;
                }
			}	
		}
		catch (Exception e) {
			System.err.printf("Errore: %s\n", e.getMessage());
			System.exit(1);
		}
	}
//gestione utente non loggato 
    public static void faseLoginUtente() throws IOException{
        System.out.printf("\n ");
        System.out.printf("> ");
        String line = scanner.nextLine();   //leggo input utente
        String command = line.trim();//pulisco la stringa letta
        switch(command){//matcho i vari comandi con quelli possibili
            case "man":
                System.out.println("non hai ancora eseguito il login, puoi eseguire le seguenti operazioni scrivendole sulla linea di comando: \n -login \n -register \n -searchHotel \n -searchAllHotels");
                break;
            case "register":
                register();
                break;
            case "login":
                login();
                break;
            case "searchHotel":
                searchHotel();
                break;
            case "searchAllHotels":
                searchAllHotels();
                break;
            case "logout":
                System.out.println("operazione non valida, non hai ancora eseguito il login!");
                break;
            case "insertReview":
                System.out.println("operazione non valida, non hai ancora eseguito il login!");
                break;
            case "showMyBadges":
                System.out.println("operazione non valida, non hai ancora eseguito il login!");
                break;
            case "showFirstRanked":
                System.out.println("operazione non valida, non hai ancora eseguito il login!");
                break;
            default:
                System.out.println("comando non valido");
                break;
            }
    } 
    //gestione utente già loggato
    public static void home() throws IOException{
        System.out.printf("\n ");
        System.out.printf("> ");
        String line = scanner.nextLine();  

        String command = line.trim();
        switch(command){
            case "man":
                System.out.println("puoi eseguire le seguenti operazioni scrivendole sulla linea di comando:\n -searchHotel \n -searchAllHotels \n -insertReview \n -showMyBadges \n -logout\n");
                break;
            case "logout":
                logout();
                break;
            case "searchHotel":
                searchHotel();
                break;
            case "searchAllHotels":
                searchAllHotels();
                break;
            case "insertReview":
                insertReview();
                break;
            case "showMyBadges":
                showMyBadges();
                break;
            case "showFirstRanked":
                showFirstRanked();
                break;
            default:
                System.out.println("comando non valido");
                break;
        }
    }
//gestione fase login
    public static void login() throws IOException{
        while(true){
            System.out.println("digita 'Q' per uscire ad ogni momento\n");
            System.out.println("inserisci username");
            System.out.printf("> ");
            String username = scanner.nextLine().trim();//leggo useername inserito
            if(username.equalsIgnoreCase("Q")) {//se digita q torno alla home
                System.out.println("\ntorno alla home");
                return;
            } // Torna al menu precedente se l'utente digita "Q"

            System.out.println("inserisci la password");
            System.out.printf("> ");
            String password = scanner.nextLine().trim();
            if(password.equalsIgnoreCase("Q")) {
                System.out.println("\ntorno alla home");
                return;
            } // Torna al menu precedente se l'utente digita "Q"

            out.println("login(" + username + "," + password + ")");//invio i dati per login al server
            String reply = in.readLine();//leggo la risposta del server
            if (reply.startsWith("operazione effettuata con successo")) status = Status.Home;//se va a buon fine aggiorno llo stato dell'untente
            System.out.println(reply);
            System.out.println("ora puoi eseguire le seguenti operazioni scrivendole sulla linea di comando:\n -searchHotel \n -searchAllHotels \n -insertReview \n -showMyBadges \n -logout");
            if(!reply.startsWith("Errore"))break;
            System.out.println("riprova!");
        }
        notificationThread.start();//avvio il thread per le notifiche
    }
//gestione registrazione nuovo utente
    public static void register() throws IOException {
        while(true){
            System.out.println("digita 'Q' per uscire ad ogni momento\n");
            System.out.println("inserisci username");
            System.out.printf("> ");
            String username = scanner.nextLine().trim();
            if(username.equalsIgnoreCase("Q")) {
                System.out.println("\ntorno alla home");
                return;
            }
            System.out.println("inserisci la password");
            System.out.printf("> ");
            String password = scanner.nextLine().trim();
            if(password.equalsIgnoreCase("Q")) {
                System.out.println("\ntorno alla home");
                return;
            }
            out.println("register(" + username + "," + password + ")");//invio i dati per la registrazione al server
            String reply = in.readLine();
            System.out.println(reply);//stampo la rispossta del server
            if(!reply.startsWith("Errore"))break;
            System.out.println("riprova!");
        }
    }
//gestione logout
    public static void logout() throws IOException{
        status = Status.FaseDiLogin_Registrazione;//aggiorno lo stato dell'utente da loggato a non loggato 
		System.out.println("ora non sei più loggato, puoi eseguire le seguenti operazioni scrivendole sulla linea di comando: \n -login \n -register \n -searchHotel \n -searchAllHotels");
    }
//gestione ricerca hotel singolo 
    public static void searchHotel() throws IOException{
        while(true){
            System.out.println("digita 'Q' per uscire ad ogni momento\n");
            System.out.println("inserisci il nome dell'hotel");
            System.out.printf("> ");
            String nome = scanner.nextLine().trim();//leggo input utente (hotel)
            if(nome.equalsIgnoreCase("Q")) {
                System.out.println("\ntorno alla home");
                return;
            }

            System.out.println("inserisci la città");
            System.out.printf("> ");
            String città = scanner.nextLine().trim();//leggo input utente(città)
            if(città.equalsIgnoreCase("Q")) {
                System.out.println("\ntorno alla home");
                return;
            }

            out.println("searchHotel(" + nome + "," + città + ")");//invio al server l'hotel da cercare
            String hotelDataString = in.readLine();//leggo dal server la risposta (dati hotel o errore)
            if(hotelDataString.startsWith("Errore")){
                System.out.println(hotelDataString);
                System.out.println("riprova!");
                continue;
            }
            System.out.println("\n");
            String[] hotelData = hotelDataString.split(";");//inserisco i dati di un hotel in un array di stringhe
            for (String datoHotel : hotelData) {//controllo i i servizi dell'hotel
                if (datoHotel.startsWith("servizi: ")){
                    String[] servizi = datoHotel.split(","); //se ci sono servizi elencati li metto in un array
                    if(servizi.length == 2) System.out.println("-non sono specificati servizi per questo hotel");
                    else{
                        System.out.println("-servizi:");
                        for (int i=1; i<servizi.length; i++) System.out.println("   " + servizi[i]);//stampo a video i servizi
                    }
                }
                else System.out.println("-" + datoHotel);//stampa i dati dell'hotel e esce dal ciclo quando li ha stampati tutti
            }
            break;
        }
    }
//cercare tutti gli hotel in una città
    public static void searchAllHotels() throws IOException{
        while(true){
            System.out.println("digita 'Q' per uscire ad ogni momento\n");
            System.out.println("inserisci la città");
            System.out.printf("> ");
            String città = scanner.nextLine().trim();//leggo la città inserita dall'utente
            if(città.equalsIgnoreCase("Q")) {
                System.out.println("\ntorno alla home");
                return;
            }
            out.println("searchAllHotels(" + città + ")");//invio al server la città in cui deve cercare glli hotel
            String reply = in.readLine();//salvo la risposta del server
            System.out.println(reply);
            if(reply.startsWith("Errore")){
                System.out.println(reply);
                System.out.println("riprova!");
                continue;
            }
            String[] hotelsData = reply.split("\\."); //salvo in un array tutti gli hotel come sopra
            for (String hotelDataString : hotelsData){
                System.out.println("\n");
                String[] hotelData = hotelDataString.split(";");//separo i dati degli hotel e li stampo come sopra
                for (String datoHotel : hotelData) {
                    if (datoHotel.startsWith("servizi: ")){
                        String[] servizi = datoHotel.split(","); 
                        if(servizi.length == 2) System.out.println("-non sono specificati servizi per questo hotel");
                        else{
                            System.out.println("-servizi:");
                            for (int i=1; i<servizi.length; i++) System.out.println("   " + servizi[i]);
                        }
                    }
                    else System.out.println("-" + datoHotel);
                }
            }
            break;
        }
    }
//aggiungi una recensione
    public static void insertReview() throws IOException{
        while(true){
            System.out.println("digita 'Q' per uscire ad ogni momento\n");
            System.out.println("inserisci il nome dell'hotel");
            System.out.printf("> ");
            String nome = scanner.nextLine().trim();//leggo input utente (nome hotel)
            if(nome.equalsIgnoreCase("Q")) {
                System.out.println("\ntorno alla home");
                return;
            }
            System.out.println("inserisci la città capoluogo");
            System.out.printf("> ");
            String città = scanner.nextLine().trim();//leggo la città
            if(città.equalsIgnoreCase("Q")) {
                System.out.println("\ntorno alla home");
                return;
            }

            System.out.println("inserisci una valutazione globale da 0 a 5");
            System.out.printf("> ");
            int globalScore;
            while (true){//leggo punteggio globale facendo tutti i controlli del caso
                String line;
                while(true){
                    line = scanner.nextLine().trim();
                    if(line.equalsIgnoreCase("Q")) {
                System.out.println("\ntorno alla home");
                return;
            }
                    try {
                        globalScore = Integer.parseInt(line);
                    } catch (NumberFormatException e) {
                        System.out.println("devi inserire un intero per la valutazione globale");
                        System.out.printf("> ");
                        continue;
                    }
                    break;
                }
                if(!(globalScore >= 0 && globalScore <=5)) {
                    System.out.println("devi inserire un intero tra 0 e 5!");
                    System.out.printf("> ");
                }
                else break;
            }

            System.out.println("inserisci una valutazione della posizione da 0 a 5");
            System.out.printf("> ");
            int positionScore;
            while (true){//leggo punteggio posizione facendo tutti i controlli del caso
                String line;
                while(true){
                    line = scanner.nextLine().trim();
                    if(line.equalsIgnoreCase("Q")) {
                System.out.println("\ntorno alla home");
                return;
            }
                    try {
                        positionScore = Integer.parseInt(line);
                    } catch (NumberFormatException e) {
                        System.out.println("devi inserire un intero per la valutazione della posizione");
                        System.out.printf("> ");
                        continue;
                    }
                    break;
                }
                if(!(positionScore >= 0 && positionScore <=5)){
                    System.out.println("devi inserire un intero tra 0 e 5!");
                    System.out.printf("> ");
                }
                else break;
            }

            System.out.println("inserisci una valutazione della pulizia da 0 a 5");
            System.out.printf("> ");
            int puliziaScore;
            while (true){//leggo punteggio pulizia facendo tutti i controlli del caso
                String line;
                while(true){
                    line = scanner.nextLine().trim();
                    if(line.equalsIgnoreCase("Q")) {
                System.out.println("\ntorno alla home");
                return;
            }
                    try {
                        puliziaScore = Integer.parseInt(line);
                    } catch (NumberFormatException e) {
                        System.out.println("devi inserire un intero per la valutazione della pulizia");
                        System.out.printf("> ");
                        continue;
                    }
                    break;
                }
                if(!(puliziaScore >= 0 && puliziaScore <=5)) {
                    System.out.println("devi inserire un intero tra 0 e 5!");
                    System.out.printf("> ");
                }

                else break;
            }

            System.out.println("inserisci una valutazione del prezzo da 0 a 5");
            System.out.printf("> ");
            int prezzoScore;
            while (true){//leggo punteggio prezzo facendo tutti i controlli del caso
                String line;
                while(true){
                    line = scanner.nextLine().trim();
                    if(line.equalsIgnoreCase("Q")) {
                System.out.println("\ntorno alla home");
                return;
            }
                    try {
                        prezzoScore = Integer.parseInt(line);
                    } catch (NumberFormatException e) {
                        System.out.println("devi inserire un intero per la valutazione del prezzo");
                        System.out.printf("> ");
                        continue;
                    }
                    break;
                }
                if(!(prezzoScore >= 0 && prezzoScore <=5)) {
                    System.out.println("devi inserire un intero tra 0 e 5!");
                    System.out.printf("> ");
                }
                else break;
            }

            System.out.println("inserisci una valutazione del servizio da 0 a 5");
            System.out.printf("> ");
            int servizioScore;
            while (true){//leggo punteggio servizi facendo tutti i controlli del caso
                String line;
                while(true){
                    line = scanner.nextLine().trim();
                    if(line.equalsIgnoreCase("Q")) {
                System.out.println("\ntorno alla home");
                return;
            }
                    try {
                        servizioScore = Integer.parseInt(line);
                    } catch (NumberFormatException e) {
                        System.out.println("devi inserire un intero per la valutazione del servizio");
                        System.out.printf("> ");
                        continue;
                    }
                    break;
                }
                if(!(servizioScore >= 0 && servizioScore <=5)) {
                    System.out.println("devi inserire un intero tra 0 e 5!");
                    System.out.printf("> ");
                }
                else break;
            }
//invio al server il comando e i parametri per aggiungere la recensione
            out.println("insertReview("+ nome + ","+ città + ","+ globalScore + ","+ positionScore + "," + puliziaScore + "," + prezzoScore + "," + servizioScore + ")");
            String reply = in.readLine();//leggo la risposta server
            System.out.println(reply);//stampo  risposta server
            if(!reply.startsWith("Errore"))break;
            System.out.println("riprova!");
        }
    }
//leggere badge utente
    public static void showMyBadges() throws IOException{
        out.println("showMyBadges()");//chiedo al server di inviarmi il badge
        String reply = in.readLine();//leggo il badge e 
        System.out.println(reply);//lo stampo
    }     
//visualizzare l'hotel con il ranking più alto 
    public static void showFirstRanked(){
        System.out.println("digita 'Q' per uscire ad ogni momento\n");
        System.out.println("inserisci la città capoluogo per vedere le ultime notifiche che hai ricevuto sugli aggiornamenti del ranking degli hotel nella città. \n Inserisci All se desideri invece vedere tutte le ultime notifiche ricevute sugli aggiornamenti nel ranking locale di ogni città");
        System.out.printf("> ");
        String command = scanner.nextLine().trim();//leggo input utente
        if(command.equalsIgnoreCase("Q")) {
                System.out.println("\ntorno alla home");
                return;
            }
        if(!command.trim().equals("All")){
            String nome_hotel = notificationMap.get(command);//chiedo l'hotel conranking più alto tra le notifiche
            if(nome_hotel == null) System.out.println("nome hotel non valido");
            else System.out.println("\n -il primo hotel nel ranking locale di " + command + " è " + nome_hotel  + " \n");
        }
        else {
            for (String key : notificationMap.keySet()) {//cerco nella ntification map l'hotel di quella città
                String nome_hotel = notificationMap.get(key);
                System.out.println("-il primo hotel nel ranking locale di " + key + " è " + nome_hotel  + " \n");
            }
        }
    }
    
    
    
    
    
    
   //thread per gestire le notifiche
	public static class NotificationThread extends Thread {
	
		public NotificationThread() {
		}
	
		public void run() {
			try (MulticastSocket multicastSocket = new MulticastSocket(multicastPort)) {	//creo un MulticastSoket	
				InetAddress group = InetAddress.getByName(multicastAddress);//converto la stringa multicastadddress  in un oggetto inetaddress
				multicastSocket.joinGroup(group);//unisco il socket al gruppo per ricevere i messaggi 
	
				byte[] buffer = new byte[1024];//creo un buffer di byte per riccevere i dati dei pacchetti 
	
				while (status == Status.Home) {//finchè l'utente è loggato 
					DatagramPacket packet = new DatagramPacket(buffer, buffer.length);//creo un pacchetto per ricevere dati 
					multicastSocket.receive(packet);//memorizzo i pacchetti riceuti dal multicastsocket
					String message = new String(packet.getData(), 0, packet.getLength());//converto i dati di un pacchetto in una stringa
					String[] parts = message.split(";");//divido la stringa per separare i ddati dell'hotel
					if (parts.length == 2) {
						String hotelName = parts[0].trim();//estraggo nome hotel
						String city = parts[1].trim();//estraggo la città
						notificationMap.put(city, hotelName);//aggiungo l'hotel alla notificationmap
					}
				}
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
	}
} 


