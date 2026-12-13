package com.miashs.fluentlyenglish.learning;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class PlacementQuestionBank {

    private static final String GRAMMAR = "Grammar";
    private static final String VOCABULARY = "Vocabulary";
    private static final String READING = "Reading";
    private static final String STRUCTURE = "Sentence structure";
    private static final String EVERYDAY = "Everyday English";
    private static final List<PlacementQuestion> QUESTIONS = createQuestions();

    private PlacementQuestionBank() {
    }

    public static List<PlacementQuestion> getQuestions() {
        return QUESTIONS;
    }

    private static List<PlacementQuestion> createQuestions() {
        List<PlacementQuestion> questions = new ArrayList<>();
        add(questions, "A1", GRAMMAR, "She ___ a student.", "is", "are", "am", "be", 0);
        add(questions, "A1", GRAMMAR, "We ___ coffee every morning.", "drink", "drinks", "drinking", "drank", 0);
        add(questions, "A1", GRAMMAR, "There ___ two books on the table.", "are", "is", "be", "was", 0);
        add(questions, "A1", VOCABULARY, "Which word means the opposite of 'hot'?", "cold", "warm", "wet", "soft", 0);
        add(questions, "A1", VOCABULARY, "You wear these on your feet.", "shoes", "gloves", "hats", "shirts", 0);
        add(questions, "A1", VOCABULARY, "Which is a family member?", "sister", "window", "kitchen", "station", 0);
        add(questions, "A1", READING, "Read: 'Mia is 12. She has a small dog called Pip.' How old is Mia?", "12", "10", "2", "20", 0);
        add(questions, "A1", READING, "Read: 'The shop opens at nine and closes at five.' When does it close?", "At five", "At nine", "At seven", "At noon", 0);
        add(questions, "A1", READING, "Read: 'Tom takes the bus to work every day.' How does Tom travel?", "By bus", "By train", "On foot", "By car", 0);
        add(questions, "A1", STRUCTURE, "Choose the sentence with correct word order.", "They live in London.", "Live they in London.", "They in London live.", "In London they lives.", 0);
        add(questions, "A1", STRUCTURE, "Put the words in the correct order: 'name / your / is / what'?", "What is your name?", "What your name is?", "Is what your name?", "Your what is name?", 0);
        add(questions, "A1", STRUCTURE, "Choose the correct question.", "Do you like music?", "You do like music?", "Like you do music?", "Do like you music?", 0);
        add(questions, "A1", EVERYDAY, "Someone says 'How are you?' Choose a suitable reply.", "I'm fine, thanks.", "My name is Ali.", "It is a pencil.", "At six o'clock.", 0);
        add(questions, "A1", EVERYDAY, "You want to ask for water politely. What do you say?", "Could I have some water, please?", "Where is water yesterday?", "I water very much.", "Water you are.", 0);
        add(questions, "A1", EVERYDAY, "You meet someone for the first time. You say:", "Nice to meet you.", "Good night, yesterday.", "See you last week.", "I am sorry you.", 0);

        add(questions, "A2", GRAMMAR, "I ___ to the market yesterday.", "went", "go", "goes", "going", 0);
        add(questions, "A2", GRAMMAR, "You ___ wear a coat; it is warm outside.", "don't have to", "mustn't to", "haven't", "couldn't to", 0);
        add(questions, "A2", GRAMMAR, "This bag is ___ than that one.", "cheaper", "more cheap", "cheapest", "the cheaper", 0);
        add(questions, "A2", VOCABULARY, "If you are exhausted, you feel very ___.", "tired", "hungry", "early", "careful", 0);
        add(questions, "A2", VOCABULARY, "A place where you can borrow books is a ___.", "library", "bakery", "factory", "stadium", 0);
        add(questions, "A2", VOCABULARY, "If you postpone a meeting, you ___ it.", "delay", "cancel forever", "attend early", "forget easily", 0);
        add(questions, "A2", READING, "Read: 'Nora missed the bus, so she walked to work. She arrived ten minutes late.' Why was Nora late?", "She missed the bus.", "She woke up early.", "She stopped for lunch.", "The office was closed.", 0);
        add(questions, "A2", READING, "Read: 'The museum is free on Tuesdays, but visitors need to book online.' What must visitors do?", "Book online", "Pay on Tuesday", "Bring a guide", "Arrive before eight", 0);
        add(questions, "A2", READING, "Read: 'Leo usually cooks, but tonight he is ordering food because he is busy.' What is Leo doing tonight?", "Ordering food", "Cooking as usual", "Shopping for a cooker", "Visiting a friend", 0);
        add(questions, "A2", STRUCTURE, "Choose the sentence with the correct present perfect form.", "I've lived here for two years.", "I live here since two years.", "I've living here two years.", "I lived here for since two years.", 0);
        add(questions, "A2", STRUCTURE, "Choose the correct word order.", "She told me that she was tired.", "She told that me she tired was.", "She me told was that tired she.", "Told she that tired was me.", 0);
        add(questions, "A2", STRUCTURE, "Complete: 'If it rains tomorrow, we ___ at home.'", "will stay", "stayed", "would stayed", "are stay", 0);
        add(questions, "A2", EVERYDAY, "You did not hear someone. What is a polite response?", "Could you say that again, please?", "Say that louder now!", "I don't hear yesterday.", "You are repeating.", 0);
        add(questions, "A2", EVERYDAY, "At a restaurant, you are ready to order. You say:", "I'd like the vegetable soup, please.", "I am the vegetable soup.", "Can I order you?", "The soup is ordering.", 0);
        add(questions, "A2", EVERYDAY, "Your friend offers help. You want to accept politely.", "That would be very helpful, thank you.", "No, I am helping you yesterday.", "What help is it?", "You should help me.", 0);

        add(questions, "B1", GRAMMAR, "By the time we arrived, the film ___.", "had started", "has started", "starts", "was start", 0);
        add(questions, "B1", GRAMMAR, "The new bridge ___ next year.", "will be completed", "will complete", "completes", "has completing", 0);
        add(questions, "B1", GRAMMAR, "She asked me where I ___ the previous evening.", "had been", "have been", "am", "will be", 0);
        add(questions, "B1", VOCABULARY, "A reliable person is someone you can ___.", "trust", "avoid", "borrow", "interrupt", 0);
        add(questions, "B1", VOCABULARY, "If a plan is affordable, it is not too ___.", "expensive", "complicated", "popular", "distant", 0);
        add(questions, "B1", VOCABULARY, "To 'look after' a child means to ___ them.", "take care of", "search for", "look at", "wait for", 0);
        add(questions, "B1", READING, "Read: 'Although the train was cheaper, Dana chose the coach because it left closer to her home.' Why did Dana choose the coach?", "It left closer to home.", "It was cheaper.", "It arrived a day earlier.", "A friend recommended the train.", 0);
        add(questions, "B1", READING, "Read: 'The report found that cycling to work improved staff wellbeing, though it did not reduce commute times.' What changed?", "Staff wellbeing improved.", "Commutes became shorter.", "Fewer people cycled.", "The report was cancelled.", 0);
        add(questions, "B1", READING, "Read: 'Sam returned the jacket because the sleeves were too short, not because of its colour.' Why did Sam return it?", "The sleeves were too short.", "He disliked the colour.", "It was too warm.", "The shop was closed.", 0);
        add(questions, "B1", STRUCTURE, "Choose the sentence with the correct relative clause.", "The woman who lives next door is a doctor.", "The woman which lives next door is a doctor.", "The woman lives who next door is a doctor.", "The woman who next door lives a doctor.", 0);
        add(questions, "B1", STRUCTURE, "Choose the best linking word: '___ the weather was poor, the event went ahead.'", "Although", "Because of", "Despite of", "However that", 0);
        add(questions, "B1", STRUCTURE, "Choose the correctly reported sentence: 'I am busy,' he said.", "He said that he was busy.", "He said that I am busy.", "He told that he busy was.", "He says he had busy.", 0);
        add(questions, "B1", EVERYDAY, "You need to disagree in a meeting tactfully.", "I see your point, though I have a different view.", "That idea is completely foolish.", "You are wrong, obviously.", "I don't listen to you.", 0);
        add(questions, "B1", EVERYDAY, "You want to clarify a deadline with a colleague.", "Just to confirm, is Friday the final deadline?", "Friday is your fault, right?", "I confirm you Friday.", "Why deadline now?", 0);
        add(questions, "B1", EVERYDAY, "You are returning an item and want a refund. You ask:", "Would it be possible to get a refund?", "Give money me now.", "I refund this yesterday.", "You can returning it?", 0);

        add(questions, "B2", GRAMMAR, "If she ___ about the delay, she would have taken another route.", "had known", "knew", "would know", "has known", 0);
        add(questions, "B2", GRAMMAR, "Rarely ___ such a thoughtful response.", "have I received", "I have received", "I received have", "did I have receive", 0);
        add(questions, "B2", GRAMMAR, "The proposal, ___ by the finance team, was approved.", "having been reviewed", "reviewing", "has reviewed", "to review", 0);
        add(questions, "B2", VOCABULARY, "A 'comprehensive' review is ___.", "thorough and complete", "brief and informal", "uncertain and biased", "late and unexpected", 0);
        add(questions, "B2", VOCABULARY, "To 'mitigate' a risk is to ___ it.", "reduce its impact", "make it unavoidable", "ignore it completely", "measure its cost only", 0);
        add(questions, "B2", VOCABULARY, "A 'plausible' explanation is one that seems ___.", "reasonable", "impossible", "irrelevant", "delayed", 0);
        add(questions, "B2", READING, "Read: 'The pilot scheme reduced energy use in two offices, but the authors cautioned that seasonal differences may explain part of the decline.' What limitation is noted?", "Seasonal differences may have affected the result.", "Energy use rose in both offices.", "The scheme lasted several years.", "The authors did not measure energy.", 0);
        add(questions, "B2", READING, "Read: 'While the review praises the novel's vivid setting, it argues that the secondary characters remain underdeveloped.' What is the review's criticism?", "Some secondary characters lack depth.", "The setting is not believable.", "The novel is too short.", "The main character is unclear.", 0);
        add(questions, "B2", READING, "Read: 'Applications rose after fees were lowered; however, completion rates stayed constant, suggesting cost was not the only barrier.' What can be inferred?", "Lower fees alone did not improve completion.", "Fewer people applied.", "The fees were increased.", "All barriers were removed.", 0);
        add(questions, "B2", STRUCTURE, "Choose the sentence with correct inversion after 'Not only'.", "Not only did the plan save time, but it also reduced costs.", "Not only the plan saved time, but it reduced costs.", "Not only did save the plan time, but costs reduced.", "Not only the plan did save time, it also costs.", 0);
        add(questions, "B2", STRUCTURE, "Choose the most coherent sentence.", "Had the data been checked earlier, the error might have been avoided.", "If the data checked earlier, the error avoided.", "Had checked the data, the error might avoid.", "The data had been checked, the error might avoiding.", 0);
        add(questions, "B2", STRUCTURE, "Choose the sentence with correct parallel structure.", "The role involves analysing data, preparing reports, and presenting findings.", "The role involves analysing data, reports are prepared, and findings.", "The role involves data analysis, to prepare reports, and findings presented.", "The role involves analyse data, report preparation, presenting findings.", 0);
        add(questions, "B2", EVERYDAY, "You need to raise a sensitive concern diplomatically.", "I may be missing some context, but could we revisit this decision?", "This decision makes no sense at all.", "You must change this immediately.", "I refuse to discuss the decision.", 0);
        add(questions, "B2", EVERYDAY, "A colleague suggests an unrealistic deadline. You respond constructively.", "Could we discuss a more workable timeline given the remaining tasks?", "That deadline is ridiculous.", "I won't do any of this.", "You should have planned better.", 0);
        add(questions, "B2", EVERYDAY, "You are unsure whether a statement is accurate. You say:", "As far as I know, that figure may need to be verified.", "That figure is definitely true, I guess.", "I know nothing; use the number.", "The figure was true tomorrow.", 0);
        return Collections.unmodifiableList(questions);
    }

    private static void add(List<PlacementQuestion> questions, String level, String skill,
                            String prompt, String a, String b, String c, String d, int correct) {
        String[] source = {a, b, c, d};
        String[] options = new String[4];
        int offset = questions.size() % 4;
        for (int index = 0; index < options.length; index++) {
            options[index] = source[(index + offset) % options.length];
        }
        questions.add(new PlacementQuestion(level, skill, prompt, options,
                (correct - offset + options.length) % options.length));
    }
}
