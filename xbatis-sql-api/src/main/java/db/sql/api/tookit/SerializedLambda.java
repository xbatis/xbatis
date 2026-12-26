package db.sql.api.tookit;

import java.io.*;
import java.util.Objects;

public final class SerializedLambda implements Serializable {

    private static final long serialVersionUID = 8025925345765570181L;

    @SuppressWarnings("serial") // Not statically typed as Serializable
    private final Object[] capturedArgs;

    private final String instantiatedMethodType;

    private final String implMethodName;

    public SerializedLambda(
            String implMethodName,
            String instantiatedMethodType,
            Object[] capturedArgs) {

        this.implMethodName = implMethodName;
        this.instantiatedMethodType = instantiatedMethodType;
        this.capturedArgs = Objects.requireNonNull(capturedArgs);
    }

    public static SerializedLambda extract(Serializable serializable) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream(); ObjectOutputStream oos = new ObjectOutputStream(baos)) {
            oos.writeObject(serializable);
            oos.flush();
            try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(baos.toByteArray())) {
                @Override
                protected Class<?> resolveClass(ObjectStreamClass desc) throws IOException, ClassNotFoundException {
                    Class<?> clazz = super.resolveClass(desc);
                    return clazz == java.lang.invoke.SerializedLambda.class ? SerializedLambda.class : clazz;
                }
            }) {
                return (SerializedLambda) ois.readObject();
            }
        } catch (IOException | ClassNotFoundException e) {
            throw new RuntimeException(e);
        }
    }

    public String getImplMethodName() {
        return implMethodName;
    }

    public int getCapturedArgCount() {
        return capturedArgs.length;
    }

    public Object getCapturedArg(int i) {
        return capturedArgs[i];
    }

    public String getInstantiatedMethodType() {
        return instantiatedMethodType;
    }
}
