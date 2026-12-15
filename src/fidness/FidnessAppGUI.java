package fidness;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.util.List;

public class FidnessAppGUI extends JFrame {
    private static final String HOST = "localhost";
    private static final int PUERTO = 5000;

    private ClienteFidnessSocket cliente;
    private Usuario usuarioActual;
    private GestorDeEjercicio gestor;
    private Rutina miRutina;

    private DefaultListModel<Ejercicio> modeloCatalogo;
    private JList<Ejercicio> listaCatalogo;
    private JTextArea txtInstrucciones;
    private DefaultListModel<Ejercicio> modeloMiRutina;
    private JList<Ejercicio> listaMiRutina;

    public FidnessAppGUI() {
        try {
            this.cliente = new ClienteFidnessSocket(HOST, PUERTO);
            this.gestor = new GestorDeEjercicio(cliente);
            this.miRutina = new Rutina("R1", "Rutina personalizada");
            mostrarLoginFrame();
        } catch (IOException e) {
            JOptionPane.showMessageDialog(
                null,
                "No se pudo conectar al servidor Fidness en " + HOST + ":" + PUERTO + ".\nAsegúrate de iniciar ServidorFidness primero.",
                "Error de conexión",
                JOptionPane.ERROR_MESSAGE
            );
            System.exit(0);
        }
    }

    private void mostrarLoginFrame() {
        setTitle("Fidness - Acceso");
        setSize(340, 210);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new GridLayout(4, 2, 10, 10));

        JLabel lblCorreo = new JLabel("Correo:");
        JTextField txtCorreo = new JTextField("cliente01@fidness.com");
        JLabel lblContra = new JLabel("Contraseña:");
        JPasswordField txtContra = new JPasswordField("2468");
        JButton btnIniciar = new JButton("Iniciar Sesión");

        btnIniciar.addActionListener((ActionEvent e) -> {
            String correo = txtCorreo.getText().trim();
            String contra = new String(txtContra.getPassword());

            try {
                Usuario autenticado = cliente.autenticar(correo, contra);
                if (autenticado != null) {
                    usuarioActual = autenticado;
                    JOptionPane.showMessageDialog(this, "Bienvenido " + usuarioActual.getNombre());
                    dispose();
                    mostrarFramesPrincipales();
                } else {
                    JOptionPane.showMessageDialog(this, "Datos incorrectos", "Error", JOptionPane.ERROR_MESSAGE);
                }
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error de red", JOptionPane.ERROR_MESSAGE);
            }
        });

        add(lblCorreo); add(txtCorreo);
        add(lblContra); add(txtContra);
        add(new JLabel("")); add(btnIniciar);

        setLocationRelativeTo(null);
        setVisible(true);
    }

    private void mostrarFramesPrincipales() {
        JFrame mainFrame = new JFrame("Fidness - " + usuarioActual.getNombre());
        mainFrame.setSize(820, 420);
        mainFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        mainFrame.setLayout(new GridLayout(1, 2, 10, 10));

        mainFrame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                cerrarCliente();
            }
        });

        JPanel panelCatalogo = new JPanel(new BorderLayout(5, 5));
        panelCatalogo.setBorder(BorderFactory.createTitledBorder("Catálogo de ejercicios"));

        JComboBox<String> cmbCategoria = new JComboBox<>(new String[]{"Todos", "Pierna", "Brazo", "Espalda"});
        modeloCatalogo = new DefaultListModel<>();
        listaCatalogo = new JList<>(modeloCatalogo);
        txtInstrucciones = new JTextArea(5, 20);
        txtInstrucciones.setEditable(false);
        txtInstrucciones.setLineWrap(true);
        txtInstrucciones.setWrapStyleWord(true);
        JButton btnAgregar = new JButton("Agregar a mi rutina");

        actualizarCatalogo("Todos");

        cmbCategoria.addActionListener(e -> actualizarCatalogo(cmbCategoria.getSelectedItem().toString()));
        listaCatalogo.addListSelectionListener(e -> {
            Ejercicio seleccionado = listaCatalogo.getSelectedValue();
            if (seleccionado != null) {
                txtInstrucciones.setText(seleccionado.getInstrucciones());
            }
        });
        btnAgregar.addActionListener(e -> {
            Ejercicio seleccionado = listaCatalogo.getSelectedValue();
            if (seleccionado != null) {
                try {
                    cliente.agregarEjercicioARutina(usuarioActual.getIdUsuario(), seleccionado.getIdEjercicio());
                    if (!miRutina.getListaEjercicios().contains(seleccionado)) {
                        miRutina.agregarEjercicio(seleccionado);
                        modeloMiRutina.addElement(seleccionado);
                    }
                } catch (IOException ex) {
                    JOptionPane.showMessageDialog(mainFrame, ex.getMessage(), "Error al guardar rutina", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        panelCatalogo.add(cmbCategoria, BorderLayout.NORTH);
        panelCatalogo.add(new JScrollPane(listaCatalogo), BorderLayout.CENTER);
        JPanel panelSurCat = new JPanel(new BorderLayout(5, 5));
        panelSurCat.add(new JScrollPane(txtInstrucciones), BorderLayout.CENTER);
        panelSurCat.add(btnAgregar, BorderLayout.SOUTH);
        panelCatalogo.add(panelSurCat, BorderLayout.SOUTH);

        JPanel panelRutina = new JPanel(new BorderLayout(5, 5));
        panelRutina.setBorder(BorderFactory.createTitledBorder("Mi rutina"));

        JTextField txtNombreRutina = new JTextField(miRutina.getNombreRutina());
        txtNombreRutina.setEditable(false);
        modeloMiRutina = new DefaultListModel<>();
        listaMiRutina = new JList<>(modeloMiRutina);

        cargarRutinaDesdeServidor();

        JPanel panelBotonesRutina = new JPanel(new GridLayout(1, 2, 5, 5));
        JButton btnEliminar = new JButton("Eliminar ejercicio");
        JButton btnExportar = new JButton("Exportar rutina a PDF");

        btnEliminar.addActionListener(e -> {
            Ejercicio seleccionado = listaMiRutina.getSelectedValue();
            if (seleccionado != null) {
                try {
                    cliente.eliminarEjercicioDeRutina(usuarioActual.getIdUsuario(), seleccionado.getIdEjercicio());
                    miRutina.eliminarEjercicio(seleccionado);
                    modeloMiRutina.removeElement(seleccionado);
                } catch (IOException ex) {
                    JOptionPane.showMessageDialog(mainFrame, ex.getMessage(), "Error al eliminar ejercicio", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        btnExportar.addActionListener(e -> {
            try {
                miRutina.exportarRutina("Mi_rutina_fidness");
                JOptionPane.showMessageDialog(mainFrame, "Rutina exportada exitosamente como Mi_rutina_fidness.pdf");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(mainFrame, ex.getMessage(), "Error al exportar", JOptionPane.ERROR_MESSAGE);
            }
        });

        panelBotonesRutina.add(btnEliminar);
        panelBotonesRutina.add(btnExportar);

        panelRutina.add(txtNombreRutina, BorderLayout.NORTH);
        panelRutina.add(new JScrollPane(listaMiRutina), BorderLayout.CENTER);
        panelRutina.add(panelBotonesRutina, BorderLayout.SOUTH);

        mainFrame.add(panelCatalogo);
        mainFrame.add(panelRutina);
        mainFrame.setLocationRelativeTo(null);
        mainFrame.setVisible(true);
    }

    private void actualizarCatalogo(String categoria) {
        modeloCatalogo.clear();
        List<Ejercicio> lista = categoria.equals("Todos") ? gestor.obtenerTodos() : gestor.buscarPorCategoria(categoria);
        for (Ejercicio ej : lista) {
            modeloCatalogo.addElement(ej);
        }
    }

    private void cargarRutinaDesdeServidor() {
        try {
            List<Ejercicio> guardados = cliente.obtenerRutinaUsuario(usuarioActual.getIdUsuario());
            miRutina.setEjercicios(guardados);
            modeloMiRutina.clear();
            for (Ejercicio ej : guardados) {
                modeloMiRutina.addElement(ej);
            }
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "No se pudo cargar la rutina: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void cerrarCliente() {
        if (cliente != null) {
            try {
                cliente.close();
            } catch (IOException ignored) {
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new FidnessAppGUI());
    }
}
