# PurduePlate

A Java tool run in the command line that ranks dining halls by nutrient efficiency, and prints the best foods for a chosen nutrient at each hall.

## The Problem

I am trying to solve the problem of planning nutrient-dense meals at dining courts. Many people want to gain weight and muscle, but it is hard to know how much protein you get at dining halls, and how to optimize your meal to get the most out of your plate.
This project solves this issue by allowing users to input their individual preferences and nutrition goals, and outputting the corresponding best dining hall and foods, as well as some good alternatives.

## How It Works

- The program calls the purdue_api through HTTPClient to collect data about dining halls, meals, and their nutritional value.
- I used Jackson to parse the resulting JSON data
- The program ranks food items on a gram of nutrient/calorie basis and attributes a score to each dining hall by looping through their menu.
- It ranks dining halls and prints most nutritious foods at the current time.
- The program allows the user to input a priority nutrient, food intolerances, and dietary restrictions. The loop skips incompatible foods and calculates score based on the priority nutrient

![System diagram](Diagram.png)

## Step-By-Step Usage Instructions

You will need to download java for this program to function
1. Clone the repository to a local folder
2. 


## Tech Stack

- **Language:** Java
- **Libraries:** Jackson 
- **APIs:** purdue_api
- **External Tools:** IntelliJ, Maven

## Roadmap

The current MVP only includes ranking dining halls, allergen information, and choosing which nutrients to optimize (default is protein).
Here are some goals for the future:
- [X] Saving preferences across multiple runs of the program
- [ ] Multi-Day Meal Plans
- [ ] Diet and calorie deficit/surplus
- [ ] Individual Food Preferences (weighing against certain disliked foods)

## Author

Nolan Andreuzzi, https://github.com/NolanAndreuzzi