package com.prestalab.auth;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.prestalab.comun.NoEncontradoException;
import com.prestalab.seguridad.TokenService;
import com.prestalab.usuario.Usuario;
import com.prestalab.usuario.UsuarioRepository;
import com.prestalab.usuario.UsuarioResumen;

@Service
public class AuthService {

    static final String CREDENCIALES_INCORRECTAS = "Correo o contraseña incorrectos";
    static final String CUENTA_DESACTIVADA = "Tu cuenta está desactivada. Acude con el administrador";

    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokens;
    private final LimiteIntentosLogin limiteIntentos;
    /** Hash de relleno: se compara aunque el correo no exista, para no revelar qué correos existen por el tiempo de respuesta. */
    private final String hashDeRelleno;

    public AuthService(UsuarioRepository usuarios, PasswordEncoder passwordEncoder, TokenService tokens,
            LimiteIntentosLogin limiteIntentos) {
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
        this.limiteIntentos = limiteIntentos;
        this.hashDeRelleno = passwordEncoder.encode("relleno-para-tiempo-constante");
    }

    @Transactional(readOnly = true)
    public SesionRespuesta login(LoginRequest solicitud) {
        limiteIntentos.verificar(solicitud.correo());
        Usuario usuario = usuarios.findByCorreoIgnoreCase(solicitud.correo().trim()).orElse(null);
        String hash = usuario != null ? usuario.getPassword() : hashDeRelleno;
        boolean coincide = passwordEncoder.matches(solicitud.password(), hash);

        if (usuario == null || !coincide) {
            limiteIntentos.registrarFallo(solicitud.correo());
            throw new BadCredentialsException(CREDENCIALES_INCORRECTAS);
        }
        if (!usuario.isActivo()) {
            throw new DisabledException(CUENTA_DESACTIVADA);
        }
        limiteIntentos.registrarExito(solicitud.correo());
        TokenService.TokenEmitido emitido = tokens.emitir(usuario);
        return new SesionRespuesta(emitido.token(), emitido.expira(), UsuarioResumen.de(usuario));
    }

    @Transactional(readOnly = true)
    public UsuarioResumen perfil(Long usuarioId) {
        Usuario usuario = usuarios.findById(usuarioId)
                .orElseThrow(() -> new NoEncontradoException("El usuario ya no existe"));
        if (!usuario.isActivo()) {
            throw new DisabledException(CUENTA_DESACTIVADA);
        }
        return UsuarioResumen.de(usuario);
    }
}
