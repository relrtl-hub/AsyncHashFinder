package com.asyncfinder.engine;

import java.util.Random;

public class HashStore {

    private final String[] passwords;
    private static final String[] COMMON_PASSWORDS = {
        "password", "123456", "12345678", "qwerty", "abc123", "monkey", "1234567",
        "letmein", "trustno1", "dragon", "baseball", "iloveyou", "master", "sunshine",
        "ashley", "bailey", "passw0rd", "shadow", "123123", "654321", "superman",
        "qazwsx", "michael", "football", "password1", "password123", "welcome",
        "hello123", "charlie", "donald", "admin", "login", "starwars", "solo",
        "princess", "cheese", "computer", "whatever", "batman", "access", "thunder",
        "summer", "spring", "winter", "autumn", "killer", "hunter", "buster",
        "soccer", "hockey", "ranger", "jordan", "phoenix", "camaro", "secret",
        "pepper", "zxcvbn", "andrew", "joshua", "matthew", "daniel", "joseph",
        "patrick", "samuel", "anthony", "andrea", "nicole", "jessica", "amanda",
        "ashley1", "michael1", "jennifer", "jordan1", "thomas", "ninja", "mustang",
        "mercury", "sparky", "penguin", "cookie", "orange", "banana", "apple",
        "grape", "peach", "cherry", "lemon", "mango", "kiwi", "melon",
        "tiger", "eagle", "falcon", "hawk", "raven", "wolf", "bear",
        "lion", "panther", "cobra", "python", "diamond", "crystal", "golden",
        "silver", "copper", "bronze", "iron", "steel", "rocket", "galaxy",
        "nebula", "comet", "aurora", "eclipse", "shadow1", "phoenix1", "dragon1",
        "master1", "login1", "admin123", "root", "toor", "pass", "test",
        "guest", "info", "mysql", "oracle", "ftp", "ssh", "http",
        "1234", "12345", "123456789", "1234567890", "000000", "111111", "222222",
        "333333", "444444", "555555", "666666", "777777", "888888", "999999",
        "abcdef", "abcdefg", "abcdefgh", "abcdefghi", "abcdefghij", "abcdefghijk",
        "aaaaaaaa", "bbbbbbbb", "cccccccc", "dddddddd", "eeeeeeee", "ffffffff",
        "a1b2c3", "x1y2z3", "m1n2o3", "p1q2r3", "s1t2u3",
        "qwerty123", "qwert123", "asdfgh", "zxcvbnm", "asdf1234",
        "p@ssword", "p@ss1234", "p@ssw0rd", "pass!@#", "pass1234",
        "changeme", "changeme1", "default", "default1", "setup",
        "secret123", "hidden", "private", "secure", "encrypted",
        "hacker", "h4ck3r", "l33t", "1337", "elite",
        "spider", "batman1", "robin", "joker", "harley",
        "red", "blue", "green", "yellow", "purple",
        "white", "black", "grey", "brown", "pink",
        "one", "two", "three", "four", "five",
        "six", "seven", "eight", "nine", "ten",
        "january", "february", "march", "april", "may",
        "june", "july", "august", "september", "october",
        "november", "december", "monday", "tuesday", "wednesday",
        "thursday", "friday", "saturday", "sunday",
        "a", "b", "c", "d", "e", "f", "g", "h", "i", "j",
        "k", "l", "m", "n", "o", "p", "q", "r", "s", "t",
        "u", "v", "w", "x", "y", "z",
        "aa", "bb", "cc", "dd", "ee", "ff", "gg", "hh", "ii", "jj",
        "kk", "ll", "mm", "nn", "oo", "pp", "qq", "rr", "ss", "tt",
        "uu", "vv", "ww", "xx", "yy", "zz",
        "aaa", "bbb", "ccc", "ddd", "eee", "fff", "ggg", "hhh", "iii", "jjj",
        "1q2w3e4r", "1qaz2wsx", "q1w2e3r4", "zxcvbnm1", "asdfghjkl",
        "qwertyuiop", "1234qwer", "qwer1234", "adminpass", "rootpass",
        "test123", "demo", "sample", "temp", "tmp",
        "love", "sex", "god", "money", "power",
        "success", "victory", "champion", "winner", "hero",
        "alpha", "beta", "gamma", "delta", "omega",
        "pacific", "atlantic", "indian", "arctic", "antarctic",
        "firefox", "chrome", "safari", "opera", "edge",
        "windows", "linux", "macos", "android", "ios",
        "google", "microsoft", "amazon", "facebook", "twitter",
        "linkedin", "github", "gitlab", "bitbucket", "stackoverflow",
        "java", "python", "javascript", "typescript", "ruby",
        "go", "rust", "swift", "kotlin", "scala",
        "spring", "django", "rails", "angular", "react",
        "nodejs", "express", "flask", "laravel", "symfony"
    };

    public HashStore(int size) {
        this.passwords = generatePasswords(size);
    }

    private String[] generatePasswords(int size) {
        String[] result = new String[size];
        Random random = new Random(42);

        for (int i = 0; i < size; i++) {
            if (i < COMMON_PASSWORDS.length) {
                result[i] = COMMON_PASSWORDS[i];
            } else {
                int len = 4 + random.nextInt(8);
                StringBuilder sb = new StringBuilder();
                for (int j = 0; j < len; j++) {
                    sb.append((char) ('a' + random.nextInt(26)));
                }
                result[i] = sb.toString();
            }
        }
        return result;
    }

    public String get(int index) {
        return passwords[index];
    }

    public int size() {
        return passwords.length;
    }

    public boolean contains(String password) {
        for (String p : passwords) {
            if (p.equals(password)) return true;
        }
        return false;
    }
}
