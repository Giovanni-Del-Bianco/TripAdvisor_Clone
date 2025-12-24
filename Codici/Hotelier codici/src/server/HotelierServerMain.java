package server;

import java.io.IOException;
import java.io.FileNotFoundException;
import java.io.PrintWriter;
import java.io.FileWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Scanner;
import java.util.concurrent.*;
import java.util.*;
import java.util.regex.Pattern;
import java.nio.file.Paths;
import java.nio.file.Files;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import java.util.regex.Matcher;
import org.json.simple.parser.ParseException;
import java.nio.file.*;
import java.io.FileReader;
import java.net.InetAddress;
import java.net.MulticastSocket;
import java.net.DatagramPacket;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.format.DateTimeFormatter;

//descrive la tipologia di badge che un utente può avere
enum Badge {
    Recensore,
    RecensoreEsperto,
    Contributore,
    ContributoreEsperto,
    ContributoreSuper
}



public class HotelierServerMain{//classe principale del server
    private static Map<Integer, HotelInfo> hotelDataMap;//hashmap che associa id, hotel
    private static Map<String, UtenteInfo> utenteDataMap;//hashmap che associa utente, nome utente
    private static Map<String, ThreadAggiornamentoRanking> cityDataMap; //associa il nome di una città a un thread che aggiorna il ranking della città

    private static int port;//porta di ascolto del server
    private static int rankingUpdateDelay;//ritardo di aggiornamenti del ranking
    private static int multicastPort;//porta utilizzata per le comunicaz. multicast
    private static int maxUtenti;//#max di utenti contemporaneamente
    private static String multicastAddress;//indirizzo ip del multicast

    //funzione per salvare il dato di un hotel in un file json
    private synchronized static void saveHotelDataToJson(HotelInfo hotelInfo) {
        try {
            /*leggo i dati già presenti nel file json e li inserisco in un JSONArray, se trovo un oggetto 
            che corrisponde all'hotel che voglio inserire, viene rimosso, in modo da non avere due copie di cui
            una non aggiornata dei dati dell'hotel che voglio inserire*/
            JSONArray hotelArray;
            //controllo se esiste un file hotels.json
            if(Files.exists(Paths.get("Hotels.json"))) {
            	//se il file esiste leggo tutto il file e lo metto in content
                String content = new String(Files.readAllBytes(Paths.get("Hotels.json")));
                //prendoo la stringa in content la scorro e inserisco gli elementi in un Jsonarray
                
                if (!content.trim().isEmpty()){
                    JSONParser jsonParser = new JSONParser();
                    hotelArray = (JSONArray) jsonParser.parse(content);
                    Iterator<Object> iterator = hotelArray.iterator();
                    while (iterator.hasNext()) {
                        JSONObject hotel = (JSONObject) iterator.next();
                        String nome = (String) hotel.get("name");
                        String città = (String) hotel.get("city");
                        if (nome.equals(hotelInfo.getNome()) && città.equals(hotelInfo.getCittà())) {
                            iterator.remove();
                            break;
                        }
                    }
                }
                else  hotelArray = new JSONArray();
            }
            //inserisco l'hotel aggiornato nel JSONArray 
            else hotelArray = new JSONArray();
            JSONObject hotelObj = new JSONObject();
            int reviews = hotelInfo.getReviews();
            hotelObj.put("name", hotelInfo.getNome());
            hotelObj.put("city", hotelInfo.getCittà());
            hotelObj.put("description", hotelInfo.getDescription());
            hotelObj.put("id", hotelInfo.getid());
            hotelObj.put("phone", hotelInfo.getPhone());
            JSONArray jsonArray = new JSONArray();
            for (String str : hotelInfo.getServices()) {
                jsonArray.add(str);
            }
            hotelObj.put("services", jsonArray);
            hotelObj.put("GlobalScore", hotelInfo.getAvgScore()*reviews);
            hotelObj.put("PositionScore", hotelInfo.getAvgPosizioneScore()*reviews);
            hotelObj.put("PuliziaScore", hotelInfo.getAvgPuliziaScore()*reviews);
            hotelObj.put("PrezzoScore", hotelInfo.getAvgPrezzoScore()*reviews);
            hotelObj.put("ServizioScore", hotelInfo.getAvgServizioScore()*reviews);
            hotelObj.put("reviews", reviews);
            hotelObj.put("localRanking", hotelInfo.getLocalRanking());
            hotelArray.add(hotelObj);
            
            try(FileWriter fileWriter = new FileWriter("Hotels.json")){
            fileWriter.write(hotelArray.toJSONString());
            fileWriter.flush();}
            catch(IOException e) {
                e.printStackTrace();
                System.out.println("Errore durante il caricamento dei dati degli hotel da file JSON.");
            }

            } catch (IOException | ParseException e) {
            e.printStackTrace();
            System.out.println("Errore durante il caricamento dei dati degli hotel da file JSON.");
           }
    }
    
    //legge dal file server-config.json i dati necessari per configurare il server
    public static void readConfigServer() {
        try {
            if(!Files.exists(Paths.get("server-config.json"))) return;
            String content = new String(Files.readAllBytes(Paths.get("server-config.json")));
            if (!content.trim().isEmpty()){
                JSONParser jsonParser = new JSONParser();
                JSONObject jsonObj = (JSONObject) jsonParser.parse(content);

                port = ((Long) jsonObj.get("port")).intValue();
                rankingUpdateDelay = ((Long) jsonObj.get("rankingUpdateDelay")).intValue();
                multicastPort = ((Long) jsonObj.get("multicastPort")).intValue();
                multicastAddress = ((String) jsonObj.get("multicastAddress"));
                maxUtenti = ((Long) jsonObj.get("maxUtenti")).intValue();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    //funzione che carica i dati degli hotel salvati precedentemente dal file JSON se esiste.
    private static void loadHotelDataFromJson() {
        try {
            // Verifica se il file "Hotels.json" esiste
            if(!Files.exists(Paths.get("Hotels.json"))) return;

            // Legge il contenuto del file JSON
            String content = new String(Files.readAllBytes(Paths.get("Hotels.json")));
            
            // Verifica se il contenuto non è vuoto
            if (!content.trim().isEmpty()){
                // Parser JSON per analizzare il contenuto
                JSONParser jsonParser = new JSONParser();
                JSONArray hotelArray = (JSONArray) jsonParser.parse(content);

                // Itera sugli oggetti hotel nel JSON array
                for (Object hotelObj : hotelArray) {
                    JSONObject hotel = (JSONObject) hotelObj;
                    String nome = (String) hotel.get("name");
                    String città = (String) hotel.get("city");
                    String descrizione = (String) hotel.get("description");
                    int id = ((Long) hotel.get("id")).intValue();
                    String phone = (String) hotel.get("phone");
                    JSONArray servicesArray = (JSONArray) hotel.get("services");
                    
                    String[] services = new String[servicesArray.size()];
                    if(services.length > 0){
                        for (int i = 0; i < servicesArray.size(); i++) {
                            services[i] = (String) servicesArray.get(i);
                        }
                    }
                    //controllo che gli score siano diversi da null se score == null li inizializzo a 0
                   Long globalScoreLong = (Long) hotel.get("GlobalScore");
                   int GlobalScore = globalScoreLong != null ? globalScoreLong.intValue() : 0;

                   Long PosizioneScoreLong = (Long) hotel.get("PosizioneScore");
                   int PosizioneScore = PosizioneScoreLong != null ? PosizioneScoreLong.intValue() : 0;
                 
                   Long PuliziaScoreLong = (Long) hotel.get("PuliziaScore");
                   int PuliziaScore = PuliziaScoreLong != null ? PuliziaScoreLong.intValue() : 0;
                
                   Long PrezzoScoreLong = (Long) hotel.get("PrezzoScore");
                   int PrezzoScore = PrezzoScoreLong != null ? PrezzoScoreLong.intValue() : 0;
                  
                   Long ServizioScoreLong = (Long) hotel.get("ServizioScore");
                   int ServizioScore = ServizioScoreLong != null ? ServizioScoreLong.intValue() : 0;
                
                   Long reviewsScoreLong = (Long) hotel.get("reviews");
                   int reviews= globalScoreLong != null ? reviewsScoreLong.intValue() : 0;
                
                   Long localRankingLong = (Long) hotel.get("localRanking");
                   int localRanking = localRankingLong != null ? localRankingLong.intValue() : 0;
                  

                    //salva i dati dell'hotel in hotelDataMap
                    HotelInfo hotelInfo = new HotelInfo(id, nome, descrizione, città, phone, services,
                    GlobalScore, PosizioneScore, ServizioScore, PuliziaScore, PrezzoScore, reviews, localRanking);
                    int hashCode = tohashCode(nome, città);
                    hotelDataMap.put(hashCode, hotelInfo);
                }
            }
        } catch (IOException | ParseException e) {
            e.printStackTrace();
            System.out.println("Errore durante il caricamento dei dati degli hotel da file JSON.");
        }
    }
    //funzione che carica i dati degli utenti dal file JSON "utenti.json" in modo simile a quello di loadHotelDataFromJson. 
    private static void loadUtenteDataFromJson() {
        try {
            if(!Files.exists(Paths.get("utenti.json"))) return;
            String content = new String(Files.readAllBytes(Paths.get("utenti.json")));
            if (!content.trim().isEmpty()){
                JSONParser jsonParser = new JSONParser();
                JSONArray utenteArray = (JSONArray) jsonParser.parse(content);
                for (Object utenteObj : utenteArray) {
                    JSONObject utente = (JSONObject) utenteObj;
                    String username = (String) utente.get("username");
                    String password = (String) utente.get("password");
                    Badge badge = Badge.valueOf((String) utente.get("badge"));
                    int reviews = ((Long) utente.get("reviews")).intValue();
                    UtenteInfo utenteInfo = new UtenteInfo(username, password, badge, reviews);
                    utenteDataMap.put(username, utenteInfo);
                }
            }
        } catch (IOException | ParseException e) {
            e.printStackTrace();
            System.out.println("Errore durante il caricamento dei dati degli utenti da file JSON.");
        }
    }
    //funzione che salva i dati di un utente nel file json "utenti.json" in modo simile a saveHotelDataToJson
    private synchronized static void saveUtenteDataToJson(UtenteInfo utenteInfo) {
        try{
            JSONArray utenteArray;
            if(Files.exists(Paths.get("utenti.json"))){
                String content = new String(Files.readAllBytes(Paths.get("utenti.json")));
                if (!content.trim().isEmpty()){
                    JSONParser jsonParser = new JSONParser();
                    utenteArray = (JSONArray) jsonParser.parse(content);
                    Iterator<Object> iterator = utenteArray.iterator();
                    while (iterator.hasNext()) {
                        JSONObject utente = (JSONObject) iterator.next();
                        String username = (String) utente.get("username");
                        if(username.equals(utenteInfo.getUserName())) {
                            iterator.remove();
                            break;
                        }

                    }
                }
                else  utenteArray = new JSONArray();
            }
            else  utenteArray = new JSONArray();
            JSONObject utenteObj = new JSONObject();
            utenteObj.put("username", utenteInfo.getUserName());
            utenteObj.put("password", utenteInfo.getPassword());
            utenteObj.put("badge", utenteInfo.getBadge().name());
            utenteObj.put("reviews", utenteInfo.getReviews());
            utenteArray.add(utenteObj);
            FileWriter fileWriter = new FileWriter("utenti.json");
            fileWriter.write(utenteArray.toJSONString());
            fileWriter.flush();
            
        } catch (IOException | ParseException e) {
            e.printStackTrace();
            System.out.println("Errore durante il caricamento dei dati degli hotel da file JSON.");
        }
    }
    
    //inserisce o aggiorna i dati di un hotel sia nella HashMap che nel file json
    public static void addHotel(HotelInfo hotel) {
        int hashCode = tohashCode(hotel.getNome(), hotel.getCittà());
        //calcola la chiave dell'hotel nella HashMap
        hotelDataMap.put(hashCode, hotel);

        saveHotelDataToJson(hotel); 
    }

    //inserisce o aggiorna i dati di un Uten sia nella HashMap che nel file json
    public static void addUtente(UtenteInfo utente) {
        utenteDataMap.put(utente.getUserName(), utente);
        saveUtenteDataToJson(utente); // Salva gli utenti dopo l'aggiunta di uno nuovo
    }


    public static void main(String [] args){
        hotelDataMap = Collections.synchronizedMap(new HashMap<>());
        utenteDataMap = new HashMap<>();
        cityDataMap = new HashMap<>();
        try {
            String content = new String(Files.readAllBytes(Paths.get("Hotels.json")));
            JSONParser jsonParser = new JSONParser();
            try {
                JSONArray hotelArray = (JSONArray) jsonParser.parse(content);
                //creo un thread per aggiornamento ranking delle città
                ScheduledExecutorService scheduledcityPool = Executors.newScheduledThreadPool(1);
                readConfigServer();
                loadHotelDataFromJson();
                loadUtenteDataFromJson();
                for (Object hotelObj : hotelArray) {
                    JSONObject hotel = (JSONObject) hotelObj;
                    int id = ((Long) hotel.get("id")).intValue();
                    String nome = (String) hotel.get("name");
                    String descrizione = (String) hotel.get("description");
                    String città = (String) hotel.get("city");
                    String phone = (String) hotel.get("phone");
                    JSONArray servicesArray = (JSONArray) hotel.get("services");
                    String[] services = new String[servicesArray.size()];
                    if(services.length > 0){
                        for (int i = 0; i < servicesArray.size(); i++) {
                            services[i] = (String) servicesArray.get(i);
                        }
                    }
                    int hashCode = tohashCode(nome, città);
                    HotelInfo hotelInfo;
                    if(!hotelDataMap.containsKey(hashCode)){
                        hotelInfo = new HotelInfo(id, nome, descrizione, città, phone, services,0,0,0,0,0,0,0);
                        addHotel(hotelInfo);
                    }
                    else hotelInfo = hotelDataMap.get(hashCode);
                    if(!cityDataMap.containsKey(città)){
                        ThreadAggiornamentoRanking cityThread = new ThreadAggiornamentoRanking();
                        scheduledcityPool.scheduleAtFixedRate(cityThread, 0, rankingUpdateDelay, TimeUnit.SECONDS);
                        cityDataMap.put(città, cityThread);
                        cityThread.addHotel(città,hotelInfo);
                    }
                    else {
                        ThreadAggiornamentoRanking cityThread = cityDataMap.get(città);
                        cityThread.addHotel(città,hotelInfo);
                    }
                }
            } catch (ParseException e) {
                e.printStackTrace();
                System.out.println("Errore durante il parsing del file JSON.");
            }

            try (ServerSocket listener = new ServerSocket(port)) {
                ExecutorService pool = Executors.newFixedThreadPool(maxUtenti);
                while (true) {
                    pool.execute(new GestoreUtente(listener.accept()));
                }
            }
        }
        catch (FileNotFoundException e) {
            e.printStackTrace();
        }
        catch (IOException e) {
            e.printStackTrace();
        }

    }
    //fuunzione che calcola e restituisce il valore hash di un hotel calcolato con nome hotel+ città
    public static int tohashCode(String nome, String città) {
        return città.hashCode() + nome.hashCode();
    }









//classe statica che definisce un hotel e tutti i suoi campi
    public static class HotelInfo {
        private int id;
        private String description;
        private String nome;
        private String città;
        private String phone;
        private String[] services;
        private Map<String,Review> reviewsMap;
        private int GlobalScore;
        private int PosizioneScore;
        private int PuliziaScore;
        private int ServizioScore;
        private int PrezzoScore;
        private int localRanking;

        public HotelInfo(int id, String nome, String description, String città, String phone, String[] services,
         int GlobalScore, int PosizioneScore, int ServizioScore, int PuliziaScore, int PrezzoScore, int reviews, int localRanking) {
            this.id = id;
            this.description = description;
            this.nome = nome;
            this.città = città;
            this.phone = phone;
            this.services = services;
            this.reviewsMap = Collections.synchronizedMap(new HashMap<>());
            this.PosizioneScore = PosizioneScore;
            this.PuliziaScore = PuliziaScore;
            this.ServizioScore = ServizioScore;
            this.PrezzoScore = PrezzoScore;
            this.GlobalScore = GlobalScore;
            this.localRanking = localRanking;
            loadReviewFromJson();
        }
        //metodi getter per recuperare i campi dell'hotel
        public int getid() {return id;}
        public String getNome() {return nome;}
        public String getCittà() {return città;}
        public String getPhone() {return phone;}
        public String getDescription() {return description;}
        public String[] getServices() {return services;}
        public int getAvgScore() {if (reviewsMap.size() == 0) return 0; else return GlobalScore/reviewsMap.size();}
        public int getLocalRanking() {return localRanking;} 
        public int getAvgPosizioneScore() {if (reviewsMap.size() == 0) return 0; else return PosizioneScore/reviewsMap.size();}
        public int getAvgPuliziaScore() {if (reviewsMap.size() == 0) return 0; else return PuliziaScore/reviewsMap.size();}
        public int getAvgPrezzoScore() {if (reviewsMap.size() == 0) return 0; else return PrezzoScore/reviewsMap.size();}
        public int getAvgServizioScore() {if (reviewsMap.size() == 0) return 0; else return ServizioScore/reviewsMap.size();}
        public int getReviews() {return reviewsMap.size();}
//aggiorna il ranking locale se il nuovo ranking è diverso da quello attuale
        public void updateLocalRanking(int i){
            if(localRanking != i){
                localRanking = i;
                //chiama addHotel per aggiornare i dati nell'hashmap e nel file json
                addHotel(this);
            }
        }
//metodo per aggiungere/aggiornare una recensione  
        public boolean addReview(String username, int GlobalReview, int PosizioneReview, int PuliziaReview, int ServizioReview, int PrezzoReview){
            boolean flag = true;
            if(!reviewsMap.containsKey(username)){
                GlobalScore += GlobalReview;
                PosizioneScore += PosizioneReview;
                PuliziaScore += PuliziaReview;
                ServizioScore += ServizioReview;
                PrezzoScore += PrezzoReview;
            }
            else{
                Review review = reviewsMap.get(username);
                if (DaysPassed(review.getDate())>1){
                    GlobalScore += GlobalReview - review.getGlobalScore();
                    PosizioneScore += PosizioneReview - review.getPosizioneScore();
                    PuliziaScore += PuliziaReview - review.getPuliziaScore();
                    ServizioScore += ServizioReview - review.getServizioScore();
                    PrezzoScore += PrezzoReview - review.getPrezzoScore();
                }
                else flag = false;
            }
            //creo un nuovo oggetto review da aggiungere alla  mappa delle recensioni con aggiungiReview
            Review review = new Review(username, GlobalReview, PosizioneReview, PuliziaReview, ServizioReview, PrezzoReview, reviewsMap.size(), LocalDate.now());
            aggiungiReview(review);
            addHotel(this);
            return flag;
        }
//metodo che calcola quanti giorni sono trascorsi dalla data fornita alla data corrente
        private static long DaysPassed(LocalDate date) {
            LocalDate now = LocalDate.now();
            long daysBetween = ChronoUnit.DAYS.between(date, now);
            return daysBetween;
        }
// metodo che calcola e restituisce il punteggio di valutazione complessivo dell'hotel
        public double getRating(){
            double sum = 0;
            double res = 0;
            int reviews = reviewsMap.size();
            try{
                Set<Map.Entry<String, Review>> entrySet = reviewsMap.entrySet();
                Iterator<Map.Entry<String, Review>> iterator = entrySet.iterator();
                //itero sulle recensioni
                while (iterator.hasNext()) {
                    Map.Entry<String, Review> entry = iterator.next();
                    Review review = entry.getValue();
                    double score = 0.5 * review.getGlobalScore() + 0.125 * review.getPosizioneScore() 
                    + 0.125 * review.getPuliziaScore() + 0.125 * review.getServizioScore() + 0.125 * review.getPrezzoScore();
                    double attualità = 1.0;
                    //calcolo dell'attualità
                    if(reviews > 0) attualità = review.getAttualità()/reviews;
                    double molt1 = 1.0;
                    //aggiustamento punteggio in base all'attualità
                    if(attualità < 0.33) molt1 = 0.5;
                    else if (attualità > 0.66) molt1 = 1.5;
                    sum += molt1*score;
                }
                //aggiustamento finale del punteggio in base al numero di recensioni
                double molt2 = 1;
                if (reviews < 5) molt2 = 0.8;
                else if (reviews > 20) molt2 = 1.2;
                res = molt2 * sum;
            }
            catch (Exception e) {
                e.printStackTrace();
            }
            return res;
        }
//metodo per aggiungere una recensione nella mappa delle recensioni con il nuìome dell'utente come chiave dell'oggetto review
        private void aggiungiReview(Review review) {
            reviewsMap.put(review.getUsername(), review);
            saveReviewToJson(review); //salvo la recensione nel file Json
        }
//metodo per caricare recensioni di un hotel da un file json
        private void loadReviewFromJson() {
            try {
            	//preparazione del file 
                String nomefile = nome + "_reviews.json";
                Path percorso = Paths.get(nomefile);
                if(!Files.exists(percorso)){
                    return;
                } 
                //lettura file 
                String content = new String(Files.readAllBytes(percorso));
                if (!content.trim().isEmpty()){
                    JSONParser jsonParser = new JSONParser();//analizzo contenuto del file in un jsonarray
                    JSONArray reviewArray = (JSONArray) jsonParser.parse(content);
                    for (Object reviewObj : reviewArray) {//itero sulle recensioni
                        JSONObject review = (JSONObject) reviewObj;
                        String username = (String) review.get("username");
                        int globalScore = ((Long) review.get("globalScore")).intValue();
                        int posizioneScore = ((Long) review.get("posizioneScore")).intValue();
                        int puliziaScore = ((Long) review.get("puliziaScore")).intValue();
                        int servizioScore = ((Long) review.get("servizioScore")).intValue();
                        int prezzoScore = ((Long) review.get("prezzoScore")).intValue();
                        int attualità = ((Long) review.get("attualità")).intValue();
                        String dateString = (String) review.get("date");

                        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
                        LocalDate localDate = LocalDate.parse(dateString, formatter);
                        
                        Review reviewInfo = new Review(username, globalScore, posizioneScore, puliziaScore, servizioScore, prezzoScore, attualità, localDate);
                        reviewsMap.put(username, reviewInfo);//aggiungo la recensione alla mappa
                    }
                }
            } catch (IOException | ParseException e) {
                e.printStackTrace();
                System.out.println("Errore durante il caricamento dei dati degli hotel da file JSON.");
            }
        }
//metodo per salvare una recensione in un file json
        private void saveReviewToJson(Review review) {
            try{//preparazione del file
                JSONArray reviewArray;
                String nomefile = nome + "_reviews.json";
                if(Files.exists(Paths.get(nomefile))) {//controllo se esiste già un file per le recensioni
                    String content = new String(Files.readAllBytes(Paths.get(nomefile)));
                    if(!content.trim().isEmpty()){
                        JSONParser jsonParser = new JSONParser();
                        reviewArray = (JSONArray) jsonParser.parse(content);
                        Iterator<Object> iterator = reviewArray.iterator();
                        while (iterator.hasNext()) {//controllo se è gia presente una recensione di quell'utente e nel caso la rimuovo
                            JSONObject reviewobj = (JSONObject) iterator.next();
                            String username = (String) reviewobj.get("username");
                            if(username.equals(review.getUsername())){
                                iterator.remove();
                                break;
                            }
                        }
                    }
                    else reviewArray = new JSONArray();
                }//
                else reviewArray = new JSONArray();
                //creo un oggetto recensione e lo aggiungo all'array di recensioni poi lo scrivo nel file
                JSONObject reviewObj = new JSONObject();
                reviewObj.put("username", review.getUsername());
                reviewObj.put("globalScore", review.getGlobalScore());
                reviewObj.put("posizioneScore", review.getPosizioneScore());
                reviewObj.put("puliziaScore", review.getPuliziaScore());
                reviewObj.put("servizioScore", review.getServizioScore());
                reviewObj.put("prezzoScore", review.getPrezzoScore());
                reviewObj.put("attualità", review.getAttualità());
                reviewObj.put("date", review.getDate().toString());
                reviewArray.add(reviewObj);
                FileWriter fileWriter = new FileWriter(nomefile);
                fileWriter.write(reviewArray.toJSONString());
                fileWriter.flush();
            } catch (IOException | ParseException e) {
                e.printStackTrace();
                System.out.println("Errore durante il caricamento dei dati degli hotel da file JSON.");
            }
        }
    
//classe per definire una recensione lasciata da un utente
        private class Review{
            private String username;
            private int globalScore;
            private int posizioneScore;
            private int puliziaScore;
            private int servizioScore;
            private int prezzoScore;
            private int attualità;
            private LocalDate date;
            public Review (String username, int globalScore, int posizioneScore, int puliziaScore, int servizioScore, int prezzoScore, int attualità, LocalDate date){
                this.globalScore = globalScore;
                this.posizioneScore = posizioneScore;
                this.puliziaScore = puliziaScore;
                this.servizioScore = servizioScore;
                this.prezzoScore = prezzoScore;
                this.attualità = attualità;
                this.username = username;
                this.date = date;
            }
            //metodi getter della classe
            public int getGlobalScore(){return globalScore;}
            public int getPosizioneScore(){return posizioneScore;}
            public int getPuliziaScore(){return puliziaScore;}
            public int getServizioScore(){return servizioScore;}
            public int getPrezzoScore(){return prezzoScore;}
            public int getAttualità(){return attualità;}
            public String getUsername(){return username;}
            public LocalDate getDate(){return date;}
        }
	}
	
	
	
	
	
	
	
	
	
	//classe per rappresentare le informazioni relative ad  un utente
    public static class UtenteInfo{
        private String username;
        private String password;
        private Badge badge;
        private int reviews;
        public UtenteInfo(String username, String password, Badge badge, int reviews){
            this.username = username;
            this.password = password; 
            this.badge = badge;
            this.reviews = reviews;
        }
        //metodi getter
        public String getPassword() {
            return password;
        }
        public String getUserName() {
            return username;
        }
        public Badge getBadge() {
            return badge;
        }
        public int getReviews(){
            return reviews;
        }
        //metodo oper incrementare il numero di recensioni dell'utente e aggiornare il suo badge
        public void addReview(){
            reviews ++;
            if(reviews >= 10 && reviews <20) badge = Badge.RecensoreEsperto;
            if(reviews >= 20 && reviews <30) badge = Badge.Contributore;
            if(reviews >= 30 && reviews <40) badge = Badge.ContributoreEsperto;
            if(reviews >= 40) badge = Badge.ContributoreSuper;
            addUtente(this);
        }
    }
	
	
	
	
	
	
	
//classe per gestire l'aggiornamento del ranking locale per tutte le città
    private static class ThreadAggiornamentoRanking implements Runnable {
        private HashMap<String, ArrayList<HotelInfo>> localRankings;//arraylist che mappa una citta in una lista di oggetti hotelinfo
        private InetAddress group;
        private MulticastSocket multicastSocket;

        ThreadAggiornamentoRanking(){
            this.localRankings = new HashMap<>();//creo nuova hasmap vuota 
            try {
                this.group = InetAddress.getByName(multicastAddress);  //provo ad ottenere l'inetaddress del gruppo multicast
                this.multicastSocket = new MulticastSocket();
                multicastSocket.joinGroup(group);  //unione al grruppo multicast
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        public void run() {
            for (Map.Entry<String, ArrayList<HotelInfo>> entry : localRankings.entrySet()) {//itero su tutto localrankings
                String città = entry.getKey();//per ogni città estraggo la lista degli hotel
                ArrayList<HotelInfo> localRanking = entry.getValue();
                //ordino gli hotel in base al punteggio in ordine decrescente decrescente
                Collections.sort(localRanking, Comparator.comparingDouble(HotelInfo::getRating).reversed());
                for (int i = 0; i < localRanking.size(); i++) {//itero sugli hotel ordinati
                    HotelInfo hotelInfo = localRanking.get(i);//ottengo il rank corrente di i
                    int oldRanking = hotelInfo.getLocalRanking();//recupero il vecchioranking
                    hotelInfo.updateLocalRanking(i);//aggiorno il ranking
                    if(oldRanking != i && i==0){//controllo se è cambiato 
                    	//preparo un pacchietto dati con nomehotel+ citta
                        String data = hotelInfo.getNome() + "; " + città;
                        byte[] bytedata = data.getBytes();
                        DatagramPacket packet = new DatagramPacket(bytedata, bytedata.length, group, multicastPort);
                        try {
                            multicastSocket.send(packet);//lo invio al multicast a tutti gli utenti
                        } catch (IOException e) {
                            e.printStackTrace();
                        }
                    }
                }
            }
        }

        public void addHotel(String città, HotelInfo hotel){
            if (!localRankings.containsKey(città)) {//controllo se localrankings contiene la città 
                localRankings.put(città, new ArrayList<>());//se non c'è aggiunge la città e una lista vuota per gli hotel
            }
            localRankings.get(città).add(hotel);//aggiungo l'hotel alla lista delle città
        }

        public int getSize(String città){//restituisce il numero di hhotel in quella città
            return localRankings.get(città).size();
        }
    }

	
	
	
	
	
	
	
	
	//classe per gestire le richieste degli utenti connessi
    private static class GestoreUtente implements Runnable {
        private Socket socket;//connessione al client
        private Scanner in;//leggo datii n ingresso
        private PrintWriter out;//inviare dati 
        private String username;
        private Pattern patterns;//espressione regolare per analizzare comandi
        GestoreUtente(Socket socket) {//prendo il socket analizzo ii campi e creo il patteern con exp regolare
            this.socket = socket; 
            String regexPattern = "(register|login|logout|searchHotel|searchAllHotels|insertReview|showMyBadges)\\((.*?)\\)";
            this.patterns = Pattern.compile(regexPattern);
        }
        public void run() {
            System.out.println("Connected: " + socket);//stampo la connessione
            try{
                this.in = new Scanner(socket.getInputStream());//creoo scanner per leggere i dati in ingresso
                this.out = new PrintWriter(socket.getOutputStream(),true);//printwriter per inviare dati al client
                while(true){
                    esegui_comandi();
                }
            }
            catch (IOException e) {//
                e.printStackTrace();//stampa lo strack trace in caso di errore
            }
        } 
        //metodo per gestire il login
        public void login(String usrname, String pwd){
            if(!utenteDataMap.containsKey(usrname)) {//controllo se l'utente è gia loggato 
                out.println("Errore: l'utente non è registrato");
            }
            else{//controllo se la password inserita è quella associata a quell'username
                if(pwd.equals(utenteDataMap.get(usrname).getPassword())){    
                    username = usrname;  
                    out.println("operazione effettuata con successo, hai eseguito il login con:"+ username);
                }
                else out.println("Errore: la password non è corretta!");
            }
        }
        //metodo per la registrazione
        public void register(String usrname, String pwd){
            if(utenteDataMap.containsKey(usrname)) {//controllo se l'username è gia stato utilizzato
                out.println("Errore: questo username è già in utilizzo");
            }
            else{//creo un utente con username e password
                UtenteInfo utenteInfo = new UtenteInfo(usrname, pwd, Badge.Recensore, 0);
                addUtente(utenteInfo);    //creo un nuovo utenteinfo  e  lo aggiungo all'utentedatamap
                out.println("l'utente è stato registrato");  
            }
        }
        //metodo per convertire i dati di un hotel in una stringa
        public String HotelData_toString(HotelInfo hotelInfo){
            String res = String.format(hotelInfo.getNome() + ";città: " + hotelInfo.getCittà() 
            + ";phone: " +  hotelInfo.getPhone() + ";descrizione: " + hotelInfo.getDescription()
            + ";servizi: ," + serviziToString(hotelInfo.getServices())); 
            if(hotelInfo.getReviews()>0){
                res += String.format(";reviews: " + hotelInfo.getReviews() +";Score: " + hotelInfo.getAvgScore() 
                + ";Posizione Score: " + hotelInfo.getAvgPosizioneScore() 
                + ";Pulizia Score: " + hotelInfo.getAvgPuliziaScore() 
                + ";Prezzo Score: " + hotelInfo.getAvgPrezzoScore() 
                + ";Servizio Score: " + hotelInfo.getAvgServizioScore());
            }
            else res += String.format(";" + hotelInfo.getNome() + " non ha ancora recensioni");
            return res;
        }
        //metodo per convertire un array di servizi in un unica stringa
        private String serviziToString(String[] servizi) {
            if (servizi == null || servizi.length == 0) return "";//controllo se l'array non è vuoto
            StringBuilder risultato = new StringBuilder("");
            risultato.append(servizi[0]);//aggiungo il primo servizio
        
            for (int i = 1; i < servizi.length; i++) {
                risultato.append(",").append(servizi[i]);//aggiungo tutti gli altri
            }

            return risultato.toString();
        }
        //metodo per cercare gli hotel 
        public void searchHotel(String nomeHotel, String città){
            int hashCode = tohashCode(nomeHotel, città); //calcolo l'hashcode dell'hotel
            HotelInfo hotelInfo = hotelDataMap.get(hashCode);//recupero l'hotel dalla mappa grazie all'hashcode
            if (hotelInfo == null) out.println("Errore: non esiste un hotel con quel nome nella città inserita");
            String res = HotelData_toString(hotelInfo);//converto i dati dell'hotel in una stringa
            out.println(res);//stampo il risultato sul printwriter
        }
        //metodo per cercare tutti gli hotel di una città
        public void searchAllHotels(String città){
            String line = "";
            if(cityDataMap.get(città) == null){//controllo se la città esiste
                out.println("Errore: città non trovata");
                return;
            } 
            int size = cityDataMap.get(città).getSize(città);//ottengo la dimensione del ranking della città per capire quanti hotel ci sono
            String [] lines = new String[size];//creo array di stringhe con dimensione = numero degli hotel
            Set<Map.Entry<Integer, HotelInfo>> hotelentrySet = hotelDataMap.entrySet();//creo un iterator per il set di voci per accedere alle coppie dell'hashmap
            Iterator<Map.Entry<Integer, HotelInfo>> iterator = hotelentrySet.iterator();
            while (iterator.hasNext()) {
                Map.Entry<Integer, HotelInfo> entry = iterator.next();
                HotelInfo hotelInfo = entry.getValue();
                if(hotelInfo.getCittà().equals(città)){                 
                    lines[hotelInfo.getLocalRanking()] = HotelData_toString(hotelInfo);//aggiungo l'hotel nella posizione del suo ranking
                }
            } 
            for(int i=0; i<lines.length-1; i++)line += lines[i] + ". "; //creo una stringa contenente tutti gli elementi dell'array(hotel)
            line += lines[lines.length-1];
            out.println(line);
        }  
        //metodo per aggiungere una recensione
        public void insertReview(String nomeHotel, String nomeCittà, int globalScore, int posizioneScore, int puliziaScore, int prezzoScore, int servizioScore){
            int key = tohashCode(nomeHotel, nomeCittà);//cerco l'hashcode per quell'hotel
            HotelInfo hotelInfo = hotelDataMap.get(key);//recupero l'hotel
            if(hotelInfo == null){
                out.println("Errore: Hotel non trovato");
                return;
            }//aggiungo la recensione 
            boolean flag = hotelInfo.addReview(username, globalScore, posizioneScore, puliziaScore, prezzoScore, servizioScore);
            UtenteInfo utenteInfo = utenteDataMap.get(username);//recupero l'username deell'utente
            utenteInfo.addReview();//aggiungo la recensione dell'utente per aggiornare il suo badge
            if(flag)out.println("l'hotel è stato recensito");
            else out.println("Errore: Devi attendere almeno un giorno prima di poter recensire nuovamente questo hotel");
        }
        //metodo per stampare il badge dell'utente
        public void showMyBadges(){
            out.println(utenteDataMap.get(username).getBadge().name());
        }
        //metodo per eseguire i comandi
        public void esegui_comandi(){
            String line = in.nextLine();   //leggo la linea di comando inserita dall'utente 
            Matcher matcher = patterns.matcher(line);//analizzo linea di input per vedere se matcha con uno dei comandi 
            if(matcher.matches()){//se il comando matcha
                String command = matcher.group(1);//estraggo il comando e i parametri 
                String [] parameters = matcher.group(2).split(",\\s*");
                switch(command){
                    case "register":
                        register(parameters[0],parameters[1]);
                        break;
                    case "login":
                        login(parameters[0],parameters[1]);
                        break;
                    case "searchHotel":
                        searchHotel(parameters[0],parameters[1]);
                        break;
                    case "searchAllHotels":
                        searchAllHotels(parameters[0]);
                        break;
                    case "insertReview":
                        insertReview(parameters[0], parameters[1], Integer.parseInt(parameters[2]), Integer.parseInt(parameters[3]),Integer.parseInt(parameters[4]),Integer.parseInt(parameters[5]),Integer.parseInt(parameters[6]));
                        break;
                    case "showMyBadges":
                        showMyBadges();
                        break;
                    default:
                        out.println("comando non valido");
                        break;
                }
            }
            else out.println("Errore: comando non valido");
        } 
    }
} 