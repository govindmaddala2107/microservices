import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

public class JavaFunction {
    public static void main(String[] args) {
        
        Function<String, Integer> getLength = word -> word.length();

        System.out.println(getLength.apply("govind")); // 6

        Consumer<String> print = word -> System.out.println(word);
        print.accept("this is govind printed from consumer"); // this is govind printed from consumer

        Supplier<String> create = () -> "This is created from supplier";
        System.out.println(create.get()); // This is created from supplier

        Predicate<Integer> isMajor = age -> age >= 18;
        System.out.println(isMajor.test(20)); // true
    }
}
