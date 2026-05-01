import javax.swing.*;
import java.awt.*;
import java.sql.*;

public class sistemaf extends JFrame {
    private JPanel panelprincipal;
    private JTextField textField1, textField2, textField3, textField4, textField5, textField6, textField7;
    private JButton button1, abrirInvercionCdtButton, cerrarInvercionCdtButton, consignarCuentaCorrienteButton;
    private JButton retirarCuentaCorrienteButton, consignarCuentaCorrienteButton1, retirarCuentaAhorroButton;
    private JButton opcion1Button, opcion2Button;

    private Connection com;

    public sistemaf() {
        conectar(); // Intenta conectar a Local o Railway automáticamente
        setContentPane(panelprincipal);
        setTitle("Cooperativa BEB - Gestión de Clientes");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // Ajuste para que la ventana se vea bien
        this.setMinimumSize(new Dimension(500, 600));
        pack();
        setLocationRelativeTo(null);

        // Listeners de los botones
        button1.addActionListener(e -> buscarCliente());
        consignarCuentaCorrienteButton.addActionListener(e -> operar("saldo_corriente", textField4, true));
        retirarCuentaCorrienteButton.addActionListener(e -> operar("saldo_corriente", textField4, false));
        consignarCuentaCorrienteButton1.addActionListener(e -> operar("saldo_ahorros", textField5, true));
        retirarCuentaAhorroButton.addActionListener(e -> operar("saldo_ahorros", textField5, false));
        abrirInvercionCdtButton.addActionListener(e -> abrirCDT());
        cerrarInvercionCdtButton.addActionListener(e -> cerrarCDT());
        opcion1Button.addActionListener(e -> registrar());
        opcion2Button.addActionListener(e -> limpiar());

        setVisible(true);
    }

    private void conectar() {
        try {
            // Lógica Híbrida para Ingeniería de Software
            String railwayUrl = System.getenv("MYSQL_URL"); // Variable que da Railway

            if (railwayUrl != null) {
                com = DriverManager.getConnection(railwayUrl);
                System.out.println("Conectado a Railway exitosamente.");
            } else {
                // Tu conexión local (Ajusta 'root' y 'tu_contraseña' según tu PC)
                String localUrl = "jdbc:mysql://localhost:3306/sistema";
                com = DriverManager.getConnection(localUrl, "root", "contraseña");
                System.out.println("Conectado a MySQL Local exitosamente.");
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null, "Error de conexión: " + e.getMessage());
        }
    }

    private void buscarCliente() {
        try {
            String sql = "SELECT * FROM cliente WHERE cedula = ?";
            PreparedStatement ps = com.prepareStatement(sql);
            ps.setInt(1, Integer.parseInt(textField2.getText()));
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                textField1.setText(rs.getString("nombre"));
                textField3.setText(rs.getString("mes"));
                textField4.setText(String.valueOf(rs.getDouble("saldo_corriente")));
                textField5.setText(String.valueOf(rs.getDouble("saldo_ahorro"))); // Ajustado a tu tabla
                textField6.setText(String.valueOf(rs.getDouble("saldo_cdt")));
                actualizarTotal();
            } else {
                JOptionPane.showMessageDialog(null, "Cliente no encontrado.");
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Error al buscar: " + e.getMessage());
        }
    }

    private void registrar() {
        if (textField1.getText().isEmpty() || textField2.getText().isEmpty()) {
            JOptionPane.showMessageDialog(null, "Nombre y Cédula son obligatorios.");
            return;
        }
        try {
            String sql = "INSERT INTO cliente (nombre, cedula, mes, saldo_corriente, saldo_ahorro, saldo_cdt) VALUES (?, ?, ?, ?, ?, ?)";
            PreparedStatement ps = com.prepareStatement(sql);
            ps.setString(1, textField1.getText());
            ps.setInt(2, Integer.parseInt(textField2.getText()));
            ps.setString(3, textField3.getText());
            ps.setDouble(4, textField4.getText().isEmpty() ? 0 : Double.parseDouble(textField4.getText()));
            ps.setDouble(5, textField5.getText().isEmpty() ? 0 : Double.parseDouble(textField5.getText()));
            ps.setDouble(6, textField6.getText().isEmpty() ? 0 : Double.parseDouble(textField6.getText()));

            ps.executeUpdate();
            JOptionPane.showMessageDialog(null, "Cliente registrado exitosamente.");
            actualizarTotal();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null, "Error: La cédula ya existe o hay un problema de red.");
        }
    }

    private void abrirCDT() {
        String montoStr = JOptionPane.showInputDialog("Monto para invertir en CDT:");
        if (montoStr == null) return;
        try {
            double monto = Double.parseDouble(montoStr);
            double corriente = Double.parseDouble(textField4.getText());
            if (corriente < monto) {
                JOptionPane.showMessageDialog(null, "Saldo insuficiente en cuenta corriente.");
                return;
            }
            String sql = "UPDATE cliente SET saldo_corriente = saldo_corriente - ?, saldo_cdt = saldo_cdt + ? WHERE cedula = ?";
            PreparedStatement ps = com.prepareStatement(sql);
            ps.setDouble(1, monto);
            ps.setDouble(2, monto);
            ps.setInt(3, Integer.parseInt(textField2.getText()));
            ps.executeUpdate();
            buscarCliente();
        } catch (Exception e) { JOptionPane.showMessageDialog(null, "Monto inválido."); }
    }

    private void cerrarCDT() {
        try {
            double cdt = Double.parseDouble(textField6.getText());
            if (cdt <= 0) return;
            double total = cdt * 1.05; // 5% de interés
            String sql = "UPDATE cliente SET saldo_corriente = saldo_corriente + ?, saldo_cdt = 0 WHERE cedula = ?";
            PreparedStatement ps = com.prepareStatement(sql);
            ps.setDouble(1, total);
            ps.setInt(2, Integer.parseInt(textField2.getText()));
            ps.executeUpdate();
            buscarCliente();
        } catch (Exception e) { JOptionPane.showMessageDialog(null, "Error al liquidar CDT."); }
    }

    private void operar(String columna, JTextField campo, boolean esSuma) {
        String montoStr = JOptionPane.showInputDialog("Ingrese Monto:");
        if (montoStr == null || montoStr.isEmpty()) return;
        try {
            double monto = Double.parseDouble(montoStr);
            if (!esSuma) monto *= -1;
            String sql = "UPDATE cliente SET " + (columna.equals("saldo_ahorros") ? "saldo_ahorro" : columna) + " = " + (columna.equals("saldo_ahorros") ? "saldo_ahorro" : columna) + " + ? WHERE cedula = ?";
            PreparedStatement ps = com.prepareStatement(sql);
            ps.setDouble(1, monto);
            ps.setInt(2, Integer.parseInt(textField2.getText()));
            ps.executeUpdate();
            buscarCliente();
        } catch (Exception e) { JOptionPane.showMessageDialog(null, "Monto inválido."); }
    }

    private void limpiar() {
        textField1.setText(""); textField2.setText(""); textField3.setText("");
        textField4.setText("0"); textField5.setText("0"); textField6.setText("0"); textField7.setText("0");
    }

    private void actualizarTotal() {
        try {
            double suma = Double.parseDouble(textField4.getText()) + Double.parseDouble(textField5.getText()) + Double.parseDouble(textField6.getText());
            textField7.setText(String.valueOf(suma));
        } catch (Exception e) { textField7.setText("0"); }
    }

    public static void main(String[] args) { new sistemaf(); }
}