package mx.edu.itshuauchinango.javatestlab.sandbox;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PackageNormalizerTest {

    @Test
    void agregaLaDeclaracionDePaqueteCuandoNoHayNinguna() {
        String resultado = PackageNormalizer.toSandboxPackage("public class Foo {}");

        assertThat(resultado).isEqualTo("package sandbox;\n\npublic class Foo {}");
    }

    @Test
    void reemplazaUnPaqueteExistenteConElNombreQueSeaPorElFijo() {
        String resultado = PackageNormalizer.toSandboxPackage("package com.miempresa.util;\n\npublic class Foo {}");

        assertThat(resultado)
                .startsWith("package sandbox;")
                .doesNotContain("com.miempresa.util");
    }

    @Test
    void noDuplicaLaDeclaracionSiYaEsSandbox() {
        String resultado = PackageNormalizer.toSandboxPackage("package sandbox;\n\npublic class Foo {}");

        assertThat(resultado).isEqualTo("package sandbox;\n\npublic class Foo {}");
    }

    @Test
    void reemplazaSoloLaPrimeraDeclaracionSiHubieraVariasLineasQueParecenPaquete() {
        // Caso borde: un comentario que menciona "package" no debe confundir al regex ni
        // generar más de un reemplazo.
        String codigo = "package com.viejo;\n\n// nota: antes vivía en package com.viejo\npublic class Foo {}";

        String resultado = PackageNormalizer.toSandboxPackage(codigo);

        assertThat(resultado).startsWith("package sandbox;");
        assertThat(resultado).contains("// nota: antes vivía en package com.viejo");
    }

    @Test
    void respetaElRestoDelCodigoSinAlterarlo() {
        String codigo = "package viejo;\n\nimport java.util.List;\n\npublic class Foo {\n    List<String> x;\n}";

        String resultado = PackageNormalizer.toSandboxPackage(codigo);

        assertThat(resultado).contains("import java.util.List;");
        assertThat(resultado).contains("List<String> x;");
    }
}
