package src;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;

public class Main {
    public static final String API = "https://api.hfs.purdue.edu/menus/v2";
    public static final HttpClient CLIENT = HttpClient.newHttpClient();

    public static String prioritizedNutrient = "Protein";
    public static void main(String[] args) {
    IO.println(getDiningHalls());
        for (String hall : getDiningHalls()) {
            printFirstItem(hall);
        }
        //  basic program structure stuff. this isn't important to this commit but I will re-add it later.
        /* IO.println("Welcome to PurduePlate. Please enter an option below to get started.");
        while(true) {
            IO.println("[1] Find a dining hall.");
            IO.println("[2] Add an allergen or intolerance.");
            IO.println("[3] Change nutrient priority.");
            int response;
            try {
                response = Integer.parseInt(IO.readln("\n"));
            } catch (NumberFormatException e) {
                response = -1;
            }
            if (response > 3 || response < 1) {
                IO.println("Please enter a valid option:");
                continue;
            }

            IO.println("Please enter an option:");

        } */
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

    // The Json tree for a menu is kind of confusingly structured
    // Each hall has a meal (lunch, dinner, etc.) which contain stations, which contain items
    public static void printFirstItem(String hall) {
        try {
            // The url for the menu api call is ([API]/locations/[dininghall]/[date])
            String encoded = URLEncoder.encode(hall, StandardCharsets.UTF_8).replace("+", "%20");
            JsonNode menu = getJsonData(API + "/locations/" + encoded + "/" + LocalDate.now());

            for (JsonNode meal : menu.path("Meals")) {
                for (JsonNode station : meal.path("Stations")) {
                    for (JsonNode item : station.path("Items")) {
                        IO.println(item.path("Name").asText());
                        IO.println(getNutrientEfficiency(item.path("ID").asText(), prioritizedNutrient));
                        return;
                    }
                }
            }
        } catch (IOException | InterruptedException e) {
            IO.println("Could not fetch menu.");
        }
    }

    /**
     * Helper method to get an item's nutrient efficiency
     * @param itemId - The id of an item, NOT its name. included in the menu json data
     * @param nutrient - String of nutrient
     * @return The "nutrient efficiency" of an item, its calories divided by the amount of the nutrient in grams.
     */
    public static double getNutrientEfficiency(String itemId, String nutrient) {
        JsonNode itemData;
        try {
            itemData = getJsonData(API + "/items/" + itemId);
        } catch (IOException | InterruptedException e) {
            return 0.0f;
        }
        // Some items don't have nutrients, like earhart pizza
        // so we skip those
        if (!itemData.path("NutritionReady").asBoolean()) {
            return 0.0;
        }
        double calories = -1.0, nutrientAmount = -1.0;
        JsonNode nutrients = itemData.path("Nutrition");
        for (JsonNode nutrientData : nutrients) {
            if (nutrientData.get("Name").asText().equals(nutrient)) {
                nutrientAmount = nutrientData.get("Value").asDouble();
            } else if (nutrientData.get("Name").asText().equals("Calories")) {
                calories = nutrientData.get("Value").asDouble();
            }
        }
        if (calories == -1.0 || nutrientAmount == -1.0) {
            return 0.0;
        }
        return calories / nutrientAmount;

    }
}