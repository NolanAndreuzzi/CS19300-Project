package src;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.*;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

public class Main {
    // These were fetched from the purdue menu API
    public static final List<String> AVAILABLE_NUTRIENTS = Arrays.asList("total fat", "sodium", "sugar",
            "dietary fiber", "protein", "calcium", "iron");
    public static final List<String> AVAILABLE_PREFERENCES = Arrays.asList("coconut", "eggs", "fish", "gluten", "milk",
            "peanuts", "sesame", "shellfish", "soy", "tree nuts", "vegetarian", "vegan", "wheat");
    public static final String API = "https://api.hfs.purdue.edu/menus/v2";
    public static final HttpClient CLIENT = HttpClient.newHttpClient();
    public static final String SAVE_FILE = "save.txt";


    public static String prioritizedNutrient = "protein";
    public static ArrayList<String> intolerances = new ArrayList<>();
    // I cache the most efficient foods from all halls because
    // 1. java doesnt have tuples so I need to use state to store them
    // 2. I dont want to calculate them again
    // 3. and I want the user to be able to get the most efficient foods from even the least efficient halls
    public static Map<String, ArrayList<JsonNode>> cachedFoods = new HashMap<>();
    // Cache data for item ids to lower API calls
    public static Map<String, JsonNode> cachedItemData = new HashMap<>();

    public static void main(String[] args) {
        loadPreferences(SAVE_FILE);
        IO.println("Welcome to PurduePlate. Please enter an option below to get started.");
        while(true) {
            IO.println("[1] Find a dining hall.");
            IO.println("[2] Add an allergen, diet, or intolerance.");
            IO.println("[3] Change nutrient priority.");
            IO.println("[4] Exit program.");
            int response;
            try {
                response = Integer.parseInt(IO.readln());
            } catch (NumberFormatException e) {
                response = -1;
            }
            if (response > 4 || response < 1) {
                IO.println("Please enter a valid option:");
                continue;
            }
            switch (response) {
                case 1 -> {
                    String time = IO.readln("Enter military time (ex. 17:00 is 5:00 PM, 02:00 is 2:00 AM), or just press enter to use current time.\n");
                    if (time.isEmpty()) {
                        rankBestDiningHalls(LocalDateTime.now());
                    } else {
                        try {
                            LocalTime parsedTime = LocalTime.parse(time);
                            rankBestDiningHalls(LocalDateTime.of(LocalDate.now(), parsedTime));
                        } catch (DateTimeException e) {
                            IO.println("Invalid time.");
                            continue;
                        }
                    }
                    IO.readln("Press enter to continue.\n");

                }
                case 2 -> {
                    if (intolerances.size() == 0) {
                        IO.println("You currently have no preferences set.");
                    }
                    else IO.println("Your current food preferences: " + String.join(", ", intolerances));

                    IO.println("Here is a list of intolerances, diets, and allergens: ");
                    IO.println("==============");
                    for (String preference : AVAILABLE_PREFERENCES) {
                        IO.println(preference);
                    }
                    IO.println("==============");
                    IO.println("Type the name of one of these to add/remove it from your list, or enter anything else to return to the main menu.");
                    String line = IO.readln();
                    if (AVAILABLE_PREFERENCES.contains(line.toLowerCase())) {
                        if (intolerances.contains(line)) {
                            IO.println("Removed " + line + " from your list.");
                            intolerances.remove(line);
                        } else {
                            IO.println("Added " + line + " to your list.");
                            intolerances.add(line);
                        }
                    }
                    savePreferences(SAVE_FILE);
                }
                case 3 -> {
                    IO.println("You are currently prioritizing: " + prioritizedNutrient);
                    IO.println("Here is a list of nutrients you can prioritize:");
                    IO.println("==============");
                    for (String nutrient : AVAILABLE_NUTRIENTS) {
                        IO.println(nutrient);
                    }
                    IO.println("==============");
                    IO.println("Type the name of one of these nutrients to prioritize that, otherwise enter something else to return.");
                    String line = IO.readln();
                    if (AVAILABLE_NUTRIENTS.contains(line.toLowerCase())) {
                        IO.println("Now prioritizing: " + line);
                        prioritizedNutrient = line.toLowerCase();
                    }
                    savePreferences(SAVE_FILE);
                } case 4 -> {
                    System.exit(0);
                }
            }

            IO.println("Please enter an option:");

        }
    }

    /**
     * Method that ranks and prints dining halls according to their scores
     * Also prints the cached best items
     *
     * @param time - the time you want to rank the dining halls at
     */
    public static void rankBestDiningHalls(LocalDateTime time) {
        IO.println("Please wait while the program loads API data...");
        HashMap<String, Double> hallEfficiencies = new HashMap<>();
        for (String hall : getDiningHalls()) {
            hallEfficiencies.put(hall, getDiningHallEfficiency(hall, time));
        }
        ArrayList<String> rankedHalls = new ArrayList<>();
        for (String hall : hallEfficiencies.keySet()) {
            if (hallEfficiencies.get(hall) <= 0.0) {
                continue;
            }
            int indexToAdd = 0;
            for (indexToAdd = 0; indexToAdd < rankedHalls.size(); indexToAdd++) {
                if (hallEfficiencies.get(hall) > hallEfficiencies.get(rankedHalls.get(indexToAdd))) {
                    break;
                }
            }
            rankedHalls.add(indexToAdd, hall);
        }
        IO.println("===============================");
        if (rankedHalls.isEmpty()) {
            IO.println("There are no valid dining courts available");
        } else {
            IO.println("The best dining hall is: " + rankedHalls.get(0));
            IO.println("The items highest in " + prioritizedNutrient + " are:");
            for (JsonNode item : cachedFoods.get(rankedHalls.get(0))) {
                IO.println(item.path("Name").asText());
            }
            for (int i = 1; i < rankedHalls.size(); i++) {
                IO.println("===============================");
                IO.println("The next best dining hall is: " + rankedHalls.get(i));
                IO.println("The items highest in " + prioritizedNutrient + " are:");
                for (JsonNode item : cachedFoods.get(rankedHalls.get(i))) {
                    IO.println(item.path("Name").asText());
                }
            }

        }
        IO.println("===============================");
        if (!intolerances.isEmpty()) {
            IO.println("Search was applied using your allergies/diets/intolerances: " + String.join(", ", intolerances));
        }
    }

    public static ArrayList<String> getDiningHalls() {
        try {
            JsonNode apiLocationData = getJsonData(API + "/locations");
            ArrayList<String> halls = new ArrayList<>();
            JsonNode locationsList = apiLocationData.path("Location");
            for (JsonNode locationData : locationsList) {
                // By default the locations include non-dining halls like 1bowl.
                // I didn't really want to include these because their menus are usually pretty stagnant
                // so I check the type value of the location JSON to filter them out
                if ("Dining Courts".equals(locationData.get("Type").asText())) {
                    halls.add(locationData.get("Name").asText());
                }

            }
            return halls;
        } catch (IOException | InterruptedException e) {
            // If we can't get the data for whatever reason, return an empty list
            // so we know something went wrong.
            return new ArrayList<>();
        }
    }

    /**
     * Helper method that gets an API HttpResponse and turns the JSON data into a Jackson JsonNode
     * @param url - The url you want to fetch
     * @return - a JsonNode created w/ response body
     * @throws IOException
     * @throws InterruptedException
     */
    public static JsonNode getJsonData(String url) throws IOException, InterruptedException {
        ObjectMapper mapper = new ObjectMapper();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Accept", "application/json")
                .GET()
                .build();
        HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 200) { // Successful yay, use jackson to create a JsonNode
            return mapper.readTree(response.body());
        } else { // Unsuccessful, so throw IOException
            throw new IOException("Failed with code " + response.statusCode());
        }

    }

    /**
     * Method that gets the nutrient efficiency of a whole dining hall
     * Adds each food item up with getNutrientEfficiency
     * @param hall - String name of the dining hall
     * @param date - Date and time to get dining hall at
     * @return - dining hall score
     */
     //The Json tree for a menu is kind of confusingly structured
     //Each hall has a meal (lunch, dinner, etc.) which contain stations, which contain items
     //Meals also have Hours, which is how I check which one is open at a given time

    public static double getDiningHallEfficiency(String hall, LocalDateTime date) {
        cachedFoods.put(hall, new ArrayList<>());
        try {
            // The url for the menu api call is ([API]/locations/[dininghall]/[date])
            LocalTime time = date.toLocalTime();
            JsonNode menu = getJsonData(API + "/locations/" + hall + "/" + date.toLocalDate());
            double efficiency = 0.0;
            // Cache the two best items from the hall so we can reference them later to tell the user
            JsonNode bestItem = null, secondBestItem = null;
            double bestEff = Double.MIN_VALUE, secondBestEff = Double.MIN_VALUE;
            String bestId = null, secondBestId = null;
            for (JsonNode meal : menu.path("Meals")) {
                JsonNode hours = meal.path("Hours");
                LocalTime startTime, endTime;
                try {
                    startTime = LocalTime.parse(hours.path("StartTime").asText());
                    endTime = LocalTime.parse(hours.path("EndTime").asText());
                } catch (DateTimeException e) {
                    continue;
                }

                // If it's breakfast, don't access lunch meals
                if (time.isBefore(startTime) || time.isAfter(endTime)) {
                    continue;
                }
                for (JsonNode station : meal.path("Stations")) {

                    // The "By Request" options are often not very accessible
                    // Having them included will probably just cloud better options
                    if (station.path("Name").asText().equals("By Request")) {
                        continue;
                    }

                    for (JsonNode item : station.path("Items")) {
                        String id = item.path("ID").asText();
                        // Fixes bug allowing multiple foods to be the best, since some items are duplicated for whatever reason
                        if (id.equals(bestId) || id.equals(secondBestId)) {
                            continue;
                        }

                        double itemEfficiency = getNutrientEfficiency(id, prioritizedNutrient);
                        if (itemEfficiency > bestEff) {
                            secondBestItem = bestItem;
                            secondBestEff = bestEff;
                            secondBestId = bestId;
                            bestItem = item;
                            bestId = id;
                            bestEff = itemEfficiency;
                        } else if (itemEfficiency > secondBestEff) {
                            secondBestItem = item;
                            secondBestEff = bestEff;
                            secondBestId = id;
                        }
                        efficiency += itemEfficiency;

                    }
                }
            }
            cachedFoods.get(hall).add(bestItem);
            cachedFoods.get(hall).add(secondBestItem);
            return efficiency;
        } catch (IOException | InterruptedException | DateTimeException e) {
            e.printStackTrace();
            return 0.0;
        }
    }

    /**
     * Helper method to get an item's nutrient efficiency
     * @param itemId - The id of an item, NOT its name. included in the menu json data
     * @param nutrient - String of nutrient
     * @return The "nutrient efficiency" of an item, its calories divided by the amount of the nutrient in grams.
     * If the item contains an allergen, efficiency is 0.0
     */
    public static double getNutrientEfficiency(String itemId, String nutrient) {
        JsonNode itemData;
        if (cachedItemData.containsKey(itemId)) {
            itemData = cachedItemData.get(itemId);
        }
        else {
            try {
                itemData = getJsonData(API + "/items/" + itemId);
                cachedItemData.put(itemId, itemData);
            } catch (IOException | InterruptedException e) {
                return 0.0f;
            }
        }

        // Some items don't have nutrients, like earhart pizza station
        // so we skip those
        if (!itemData.path("NutritionReady").asBoolean()) {
            return 0.0;
        }
        double calories = -1.0, nutrientAmount = -1.0;
        JsonNode nutrients = itemData.path("Nutrition");
        JsonNode allergens = itemData.path("Allergens");
        if (!intolerances.isEmpty()) {
            for (JsonNode allergenData : allergens) {
                // ignored case so users can input capital letters if they want
                String name = allergenData.path("Name").asText().toLowerCase();
                if (intolerances.contains(name)) {
                    boolean isPresent = allergenData.path("Value").asBoolean();
                    // Vegetarian and vegan options SHOULD appear if they match the diets
                    if ("vegetarian".equals(name) || "vegan".equals(name)) {
                        if (!isPresent) {
                            return 0.0;
                        }
                    }
                    // Foods with allergies like peanuts should NOT appear if they are present
                    else {
                        if (isPresent) {
                            return 0.0;
                        }
                    }
                }
            }
        }
        for (JsonNode nutrientData : nutrients) {

            if (nutrientData.get("Name").asText().equalsIgnoreCase(nutrient)) {
                nutrientAmount = nutrientData.get("Value").asDouble();
            } else if (nutrientData.get("Name").asText().equalsIgnoreCase("Calories")) {
                calories = nutrientData.get("Value").asDouble();
            }
        }
        // Check if serving is less than 1g to not only avoid division by zero,
        // but also get rid of things like shredded lettuce counting as "high protein" because of its
        // 4 calorie servings
        if (calories <= 0.0 || nutrientAmount <= 1.0) {
            return 0.0;
        }
        //
        double score = nutrientAmount / calories;
        // Tend the score toward items with higher nutrient amounts, even if nutrients per calorie are technically lower.
        // For example, broccoli florets are counted as higher protein than chicken strips without this change.
        // Even though broccoli florets technically have higher g/c, the protein is much easier to get with the chicken
        // The division by 10 is kind of random, but it experimentally works.
        score += nutrientAmount / 10;
        return score;

    }

    // self-explanatory, writes the current preferences and intolerances to a save file
    public static void savePreferences(String file) {
        try {
            PrintWriter writer = new PrintWriter(file);
            writer.println(prioritizedNutrient);
            writer.println(String.join(", ", intolerances));
            writer.close();
        } catch (FileNotFoundException e) {
            IO.println("Could not save preferences: " + e.getMessage());
        }

    }

    // same thing but loads them
    public static void loadPreferences(String file) {
        try {
            BufferedReader reader = new BufferedReader(new FileReader(file));
            prioritizedNutrient = reader.readLine();
            intolerances = new ArrayList<>(List.of(reader.readLine().split(", ")));
            reader.close();
            IO.println("Existing preferences loaded.");
            IO.println("Prioritizing nutrient: " + prioritizedNutrient);
            IO.println("Intolerances/Dietary restrictions: " + String.join(", ", intolerances));
        } catch (IOException e) {
            IO.println("No existing preferences.");
        }
    }
}