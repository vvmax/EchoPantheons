import java.io.IOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.reflect.AccessFlag;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipFile;

/**
 * Verify the final post-remapping names without loading any game classes.
 * Minecraft superclasses are deliberately outside the candidate set.
 * They cannot implement mod interfaces reliably after Forge remaps names.
 */
public final class CheckInterfaces {
    private static final String MOD="dev/echopantheons/";
    private final Map<String,ClassModel> types=new HashMap<>();
    private final List<String> missing=new ArrayList<>();
    private int checks;

    private void read(String path)throws IOException{
        var parser=ClassFile.of();
        try(var jar=new ZipFile(path)){
            for(var entries=jar.entries();entries.hasMoreElements();){
                var entry=entries.nextElement();
                if(!entry.getName().startsWith(MOD)||!entry.getName().endsWith(".class"))continue;
                try(var in=jar.getInputStream(entry)){
                    var type=parser.parse(in.readAllBytes());
                    types.put(type.thisClass().asInternalName(),type);
                }
            }
        }
    }

    private void collect(ClassModel type,Set<ClassModel> interfaces,Set<String> implemented){
        if(type.flags().has(AccessFlag.INTERFACE)&&!interfaces.add(type))return;
        for(var method:type.methods()){
            var flags=method.flags();
            if(flags.has(AccessFlag.PUBLIC)&&!flags.has(AccessFlag.ABSTRACT)&&!flags.has(AccessFlag.STATIC))
                implemented.add(method.methodName().stringValue()+method.methodType().stringValue());
        }
        type.superclass().map(c->types.get(c.asInternalName()))
            .ifPresent(parent->collect(parent,interfaces,implemented));
        for(var api:type.interfaces()){
            var parent=types.get(api.asInternalName());
            if(parent!=null)collect(parent,interfaces,implemented);
        }
    }

    private void verify(String name,ClassModel type){
        if(type.flags().has(AccessFlag.ABSTRACT)||type.flags().has(AccessFlag.INTERFACE))return;
        Set<ClassModel> interfaces=new HashSet<>();
        Set<String> implemented=new HashSet<>();
        collect(type,interfaces,implemented);
        for(var api:interfaces){
            for(var method:api.methods()){
                if(!method.flags().has(AccessFlag.ABSTRACT))continue;
                String key=method.methodName().stringValue()+method.methodType().stringValue();
                checks++;
                if(!implemented.contains(key))missing.add(name+" does not implement "+
                    api.thisClass().asInternalName()+"."+key);
            }
        }
    }

    private void check(String path)throws IOException{
        read(path);
        types.forEach(this::verify);
        if(!missing.isEmpty())throw new IllegalStateException(String.join("\n",missing));
        if(checks==0)throw new IllegalStateException("No interface methods found in "+path);
        System.out.println("INTERFACES_PASS "+checks+" declarations in "+path);
    }

    public static void main(String[] args)throws Exception{
        if(args.length==0)throw new IllegalArgumentException("Expected packaged JARs");
        for(String path:args)new CheckInterfaces().check(path);
    }
}
