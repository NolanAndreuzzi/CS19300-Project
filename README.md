# PurduePlate

A Java tool run in the command line that ranks dining halls by nutrient efficiency, and prints the best foods for a chosen nutrient at each hall.

## The Problem

I am trying to solve the problem of planning nutrient-dense meals at dining courts. Many people want to gain weight and muscle, but it is hard to know how much protein you get at dining halls, and how to optimize your meal to get the most out of your plate.
This project solves this issue by allowing users to input their individual preferences and nutrition goals, and outputting the corresponding best dining hall and foods, as well as some good alternatives.

## How It Works

- The program calls the purdue_api through HTTPClient to collect data about dining halls, meals, and their nutritional value.
- I used Jackson to parse the resulting JSON data
- The program ranks food items on a gram of nutrient per calorie basis and attributes a score to each dining hall by looping through their menu.
- It ranks dining halls and prints most nutritious foods at the current time.
- The program allows the user to input a priority nutrient, food intolerances, and dietary restrictions. The loop skips incompatible foods and calculates score based on the priority nutrient

![System diagram](Diagram.png)

## Step-By-Step Usage Instructions

You will need to download [Java](https://www.oracle.com/java/technologies/downloads/#java27) with at least version 27 for this program to function.
1. Clone the repository to a local folder
2. Open the repository folder in your terminal
3. Run `java -jar PurduePlate.jar`
4. Enjoy!

Example Output:
```
Welcome to PurduePlate. Please enter an option below to get started.
[1] Find a dining hall.
[2] Add an allergen, diet, or intolerance.
[3] Change nutrient priority.
[4] Exit program.
1
Enter military time (ex. 17:00 is 5:00 PM, 02:00 is 2:00 AM), or just press enter to use current time.

Please wait while the program loads API data...
===============================
The best dining hall is: Earhart
The items highest in iron are:
Vegan Quinoa and Peppers
Long Grain Rice
===============================
The next best dining hall is: Wiley
The items highest in iron are:
Rotini
Long Grain Rice
===============================
The next best dining hall is: Hillenbrand
The items highest in iron are:
Hamburger Bun
Rotini
===============================
The next best dining hall is: Ford
The items highest in iron are:
Roasted Butternut Cassoulet
Baked Beans
===============================
The next best dining hall is: Windsor
The items highest in iron are:
Hamburger Bun
Crispy Turmeric Chickpeas
===============================
Search was applied using your allergies/diets/intolerances: vegan
```


## Tech Stack

- **Language:** Java
- **Libraries:** Jackson 
- **APIs:** purdue_api
- **External Tools:** IntelliJ, Maven

## Roadmap

The current MVP only includes ranking dining halls, allergen information, and choosing which nutrients to optimize (default is protein).
Here are some goals for the future:
- [X] Saving preferences across multiple runs of the program
- [ ] Diet and calorie deficit/surplus
- [ ] Individual Food Preferences (weighing against certain disliked foods)

## Demo

[Link to Video](https://www.youtube.com/watch?v=eV_5a9Um2CY)

## Author

Nolan Andreuzzi, https://github.com/NolanAndreuzzi