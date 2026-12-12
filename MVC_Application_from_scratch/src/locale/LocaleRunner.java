package locale;

import java.util.Locale;
import java.util.ResourceBundle;

public class LocaleRunner {

    public static void main(String[] args) {

        Locale localeRu = new Locale("ru", "RU");
        
        Locale localeEn = new Locale("en", "EN");
        
        var translations1 = ResourceBundle.getBundle("translations", localeRu);
        System.out.println(translations1.getString("page.login.password"));
        
        var translations2 = ResourceBundle.getBundle("translations", localeEn);
        System.out.println(translations2.getString("page.login.password"));
      
    }
}