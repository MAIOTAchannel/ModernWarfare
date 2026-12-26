import java.lang.classfile.ClassFile;
import java.lang.classfile.constantpool.MemberRefEntry;
import java.lang.classfile.constantpool.MethodRefEntry;
import java.lang.classfile.constantpool.InterfaceMethodRefEntry;
import java.lang.reflect.Executable;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/** jar の中の、メソッドとフィールドへの参照が、ある版のサーバーの API にすべてあるかを調べる。使い方: java LinkCheck.java <jar> <クラスパス> */
class LinkCheck {
    public static void main(String[] a) throws Exception {
        List<URL> l = new ArrayList<>();
        l.add(Path.of(a[0]).toUri().toURL());
        for (String s : a[1].split(";")) l.add(Path.of(s).toUri().toURL());
        TreeSet<String> bad = new TreeSet<>();
        int n = 0;
        try (URLClassLoader cl = new URLClassLoader(l.toArray(URL[]::new), ClassLoader.getPlatformClassLoader());
             var fs = java.nio.file.FileSystems.newFileSystem(Path.of(a[0])); var files = Files.walk(fs.getPath("/"))) {
            for (Path p : files.filter(f -> f.toString().endsWith(".class")).toList())
                for (var e : ClassFile.of().parse(Files.readAllBytes(p)).constantPool()) {
                    if (!(e instanceof MemberRefEntry m)) continue;
                    String owner = m.owner().asInternalName();
                    if (owner.startsWith("[") || owner.startsWith("java/")) continue;
                    n++;
                    String name = m.name().stringValue(), type = m.type().stringValue();
                    try {
                        Class<?> c = Class.forName(owner.replace('/', '.'), false, cl);
                        boolean method = m instanceof MethodRefEntry || m instanceof InterfaceMethodRefEntry;
                        if (method && m instanceof InterfaceMethodRefEntry != c.isInterface()) bad.add(owner + " の interface/class が違う");
                        if (!find(c, name, type, method)) bad.add(owner + "." + name + " " + type);
                    } catch (ClassNotFoundException | LinkageError x) { bad.add(owner + " が無い: " + x); }
                }
        }
        bad.forEach(s -> System.out.println("LINK FAIL " + s));
        System.out.println("LINK DONE refs=" + n + " fail=" + bad.size());
    }

    static boolean find(Class<?> c, String name, String type, boolean method) {
        if (c == null) return false;
        if (method) {
            for (Executable x : name.equals("<init>") ? c.getDeclaredConstructors() : c.getDeclaredMethods())
                if ((name.equals("<init>") || x.getName().equals(name)) && desc(x).equals(type)) return true;
        } else for (var f : c.getDeclaredFields()) if (f.getName().equals(name) && f.getType().descriptorString().equals(type)) return true;
        if (name.equals("<init>")) return false;
        if (find(c.getSuperclass(), name, type, method)) return true;
        for (Class<?> i : c.getInterfaces()) if (find(i, name, type, method)) return true;
        return c.isInterface() && find(Object.class, name, type, method);
    }

    static String desc(Executable x) {
        StringBuilder b = new StringBuilder("(");
        for (Class<?> p : x.getParameterTypes()) b.append(p.descriptorString());
        return b.append(')').append(x instanceof java.lang.reflect.Method m ? m.getReturnType().descriptorString() : "V").toString();
    }
}
