import java.sql.*;
import java.util.*;

public class BoardManager {
    private static final String DB_URL = "jdbc:mysql://localhost:3306/board_manager";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "SUA_SENHA_AQUI";

    private Scanner sc = new Scanner(System.in);

    public void menuPrincipal() {
        while (true) {
            System.out.println("\n--- Menu Principal ---");
            System.out.println("1. Criar novo board");
            System.out.println("2. Selecionar board");
            System.out.println("3. Excluir boards");
            System.out.println("4. Sair");
            String op = sc.nextLine();
            switch (op) {
                case "1": criarBoard(); break;
                case "2": selecionarBoard(); break;
                case "3": excluirBoards(); break;
                case "4": return;
                default: System.out.println("Opção inválida.");
            }
        }
    }

    private Connection connectDb() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
    }

    private void criarBoard() {
        try (Connection conn = connectDb()) {
            System.out.print("Nome do board: ");
            String nome = sc.nextLine();
            PreparedStatement ps = conn.prepareStatement("INSERT INTO boards (name) VALUES (?)", Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, nome);
            ps.executeUpdate();
            ResultSet rs = ps.getGeneratedKeys();
            rs.next();
            int boardId = rs.getInt(1);

            List<String> tipos = new ArrayList<>();
            List<String> nomes = new ArrayList<>();
            for (int i = 0; i < 3; i++) {
                System.out.print("Nome da coluna " + (i+1) + ": ");
                String nomeCol = sc.nextLine();
                System.out.print("Tipo (inicial, pendente, final, cancelamento): ");
                String tipo = sc.nextLine();
                if (!Arrays.asList("inicial", "pendente", "final", "cancelamento").contains(tipo)) {
                    System.out.println("Tipo inválido.");
                    return;
                }
                if (tipos.contains(tipo) && !tipo.equals("pendente")) {
                    System.out.println("Só pode haver uma coluna de cada tipo (exceto pendente).");
                    return;
                }
                tipos.add(tipo);
                nomes.add(nomeCol);
            }
            while (true) {
                System.out.print("Adicionar coluna pendente extra? (s/n): ");
                String add = sc.nextLine();
                if (add.equalsIgnoreCase("s")) {
                    System.out.print("Nome da coluna: ");
                    String nomeCol = sc.nextLine();
                    tipos.add("pendente");
                    nomes.add(nomeCol);
                } else {
                    break;
                }
            }
            // Validação de ordem
            if (!tipos.get(0).equals("inicial") || !tipos.get(tipos.size()-1).equals("cancelamento") || !tipos.contains("final")) {
                System.out.println("Ordem das colunas inválida.");
                return;
            }
            int finalIdx = tipos.indexOf("final");
            if (finalIdx != tipos.size()-2) {
                System.out.println("Coluna final deve ser a penúltima.");
                return;
            }
            for (int i = 0; i < tipos.size(); i++) {
                PreparedStatement psCol = conn.prepareStatement("INSERT INTO columns (board_id, name, position, type) VALUES (?, ?, ?, ?)");
                psCol.setInt(1, boardId);
                psCol.setString(2, nomes.get(i));
                psCol.setInt(3, i+1);
                psCol.setString(4, tipos.get(i));
                psCol.executeUpdate();
            }
            System.out.println("Board criado com sucesso.");
        } catch (SQLException e) {
            System.out.println("Erro ao criar board: " + e.getMessage());
        }
    }

    private void selecionarBoard() {
        try (Connection conn = connectDb()) {
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery("SELECT id, name FROM boards");
            List<Integer> ids = new ArrayList<>();
            while (rs.next()) {
                System.out.println(rs.getInt("id") + " - " + rs.getString("name"));
                ids.add(rs.getInt("id"));
            }
            if (ids.isEmpty()) {
                System.out.println("Nenhum board cadastrado.");
                return;
            }
            System.out.print("ID do board para selecionar: ");
            int boardId = Integer.parseInt(sc.nextLine());
            if (!ids.contains(boardId)) {
                System.out.println("ID inválido.");
                return;
            }
            manipularBoard(boardId);
        } catch (SQLException e) {
            System.out.println("Erro: " + e.getMessage());
        }
    }

    private void excluirBoards() {
        try (Connection conn = connectDb()) {
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery("SELECT id, name FROM boards");
            List<Integer> ids = new ArrayList<>();
            while (rs.next()) {
                System.out.println(rs.getInt("id") + " - " + rs.getString("name"));
                ids.add(rs.getInt("id"));
            }
            if (ids.isEmpty()) {
                System.out.println("Nenhum board cadastrado.");
                return;
            }
            System.out.print("ID do board para excluir: ");
            int boardId = Integer.parseInt(sc.nextLine());
            if (!ids.contains(boardId)) {
                System.out.println("ID inválido.");
                return;
            }
            PreparedStatement ps = conn.prepareStatement("DELETE FROM boards WHERE id=?");
            ps.setInt(1, boardId);
            ps.executeUpdate();
            System.out.println("Board excluído.");
        } catch (SQLException e) {
            System.out.println("Erro: " + e.getMessage());
        }
    }

    private void manipularBoard(int boardId) {
        while (true) {
            System.out.println("\n--- Menu Board ---");
            System.out.println("1. Criar card");
            System.out.println("2. Mover card para próxima coluna");
            System.out.println("3. Cancelar card");
            System.out.println("4. Bloquear card");
            System.out.println("5. Desbloquear card");
            System.out.println("6. Relatório de tempo de tarefas");
            System.out.println("7. Relatório de bloqueios");
            System.out.println("8. Fechar board");
            String op = sc.nextLine();
            switch (op) {
                case "1": criarCard(boardId); break;
                case "2": moverCard(boardId); break;
                case "3": cancelarCard(boardId); break;
                case "4": bloquearCard(boardId); break;
                case "5": desbloquearCard(boardId); break;
                case "6": relatorioTarefas(boardId); break;
                case "7": relatorioBloqueios(boardId); break;
                case "8": return;
                default: System.out.println("Opção inválida.");
            }
        }
    }

    private void criarCard(int boardId) {
        try (Connection conn = connectDb()) {
            System.out.print("Título do card: ");
            String title = sc.nextLine();
            System.out.print("Descrição: ");
            String desc = sc.nextLine();
            PreparedStatement psCol = conn.prepareStatement("SELECT id FROM columns WHERE board_id=? AND type='inicial'");
            psCol.setInt(1, boardId);
            ResultSet rsCol = psCol.executeQuery();
            if (!rsCol.next()) {
                System.out.println("Coluna inicial não encontrada.");
                return;
            }
            int colId = rsCol.getInt(1);
            Timestamp now = new Timestamp(System.currentTimeMillis());
            PreparedStatement psCard = conn.prepareStatement(
                "INSERT INTO cards (board_id, column_id, title, description, created_at) VALUES (?, ?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS
            );
            psCard.setInt(1, boardId);
            psCard.setInt(2, colId);
            psCard.setString(3, title);
            psCard.setString(4, desc);
            psCard.setTimestamp(5, now);
            psCard.executeUpdate();
            ResultSet rsCard = psCard.getGeneratedKeys();
            rsCard.next();
            int cardId = rsCard.getInt(1);
            PreparedStatement psMov = conn.prepareStatement(
                "INSERT INTO card_movements (card_id, from_column_id, to_column_id, moved_at) VALUES (?, NULL, ?, ?)"
            );
            psMov.setInt(1, cardId);
            psMov.setInt(2, colId);
            psMov.setTimestamp(3, now);
            psMov.executeUpdate();
            System.out.println("Card criado.");
        } catch (SQLException e) {
            System.out.println("Erro ao criar card: " + e.getMessage());
        }
    }

    private void moverCard(int boardId) {
        try (Connection conn = connectDb()) {
            PreparedStatement ps = conn.prepareStatement(
                "SELECT c.id, c.title, c.blocked, col.position FROM cards c JOIN columns col ON c.column_id=col.id WHERE c.board_id=?"
            );
            ps.setInt(1, boardId);
            ResultSet rs = ps.executeQuery();
            List<Integer> ids = new ArrayList<>();
            Map<Integer, Integer> cardCol = new HashMap<>();
            while (rs.next()) {
                System.out.println(rs.getInt(1) + " - " + rs.getString(2) + " (Bloqueado: " + rs.getBoolean(3) + ") - Posição: " + rs.getInt(4));
                ids.add(rs.getInt(1));
                cardCol.put(rs.getInt(1), rs.getInt(4));
            }
            if (ids.isEmpty()) {
                System.out.println("Nenhum card disponível.");
                return;
            }
            System.out.print("ID do card para mover: ");
            int cardId = Integer.parseInt(sc.nextLine());
            if (!ids.contains(cardId)) {
                System.out.println("ID inválido.");
                return;
            }
            PreparedStatement psCard = conn.prepareStatement("SELECT blocked, column_id FROM cards WHERE id=?");
            psCard.setInt(1, cardId);
            ResultSet rsCard = psCard.executeQuery();
            rsCard.next();
            if (rsCard.getBoolean(1)) {
                System.out.println("Card bloqueado, não pode ser movido.");
                return;
            }
            int colId = rsCard.getInt(2);
            PreparedStatement psPos = conn.prepareStatement("SELECT position FROM columns WHERE id=?");
            psPos.setInt(1, colId);
            ResultSet rsPos = psPos.executeQuery();
            rsPos.next();
            int pos = rsPos.getInt(1);
            PreparedStatement psCols = conn.prepareStatement("SELECT id, position, type FROM columns WHERE board_id=? ORDER BY position");
            psCols.setInt(1, boardId);
            ResultSet rsCols = psCols.executeQuery();
            List<Integer> colIds = new ArrayList<>();
            List<String> colTypes = new ArrayList<>();
            while (rsCols.next()) {
                colIds.add(rsCols.getInt(1));
                colTypes.add(rsCols.getString(3));
            }
            int idx = colIds.indexOf(colId);
            if (idx == -1 || idx+1 >= colIds.size()-1) {
                System.out.println("Card já está na última coluna possível.");
                return;
            }
            if (colTypes.get(idx+1).equals("cancelamento")) {
                System.out.println("Use a opção de cancelar card para mover para cancelamento.");
                return;
            }
            int nextColId = colIds.get(idx+1);
            Timestamp now = new Timestamp(System.currentTimeMillis());
            PreparedStatement psUpdate = conn.prepareStatement("UPDATE cards SET column_id=? WHERE id=?");
            psUpdate.setInt(1, nextColId);
            psUpdate.setInt(2, cardId);
            psUpdate.executeUpdate();
            PreparedStatement psMov = conn.prepareStatement(
                "INSERT INTO card_movements (card_id, from_column_id, to_column_id, moved_at) VALUES (?, ?, ?, ?)"
            );
            psMov.setInt(1, cardId);
            psMov.setInt(2, colId);
            psMov.setInt(3, nextColId);
            psMov.setTimestamp(4, now);
            psMov.executeUpdate();
            System.out.println("Card movido.");
        } catch (SQLException e) {
            System.out.println("Erro ao mover card: " + e.getMessage());
        }
    }

    private void cancelarCard(int boardId) {
        try (Connection conn = connectDb()) {
            PreparedStatement ps = conn.prepareStatement(
                "SELECT c.id, c.title, c.blocked FROM cards c WHERE c.board_id=?"
            );
            ps.setInt(1, boardId);
            ResultSet rs = ps.executeQuery();
            List<Integer> ids = new ArrayList<>();
            Map<Integer, Integer> cardCol = new HashMap<>();
            while (rs.next()) {
                System.out.println(rs.getInt(1) + " - " + rs.getString(2) + " (Bloqueado: " + rs.getBoolean(3) + ")");
                ids.add(rs.getInt(1));
            }
            if (ids.isEmpty()) {
                System.out.println("Nenhum card disponível.");
                return;
            }
            System.out.print("ID do card para cancelar: ");
            int cardId = Integer.parseInt(sc.nextLine());
            if (!ids.contains(cardId)) {
                System.out.println("ID inválido.");
                return;
            }
            PreparedStatement psCard = conn.prepareStatement("SELECT blocked, column_id FROM cards WHERE id=?");
            psCard.setInt(1, cardId);
            ResultSet rsCard = psCard.executeQuery();
            rsCard.next();
            if (rsCard.getBoolean(1)) {
                System.out.println("Card bloqueado, não pode ser movido.");
                return;
            }
            int colId = rsCard.getInt(2);
            PreparedStatement psCancelCol = conn.prepareStatement("SELECT id FROM columns WHERE board_id=? AND type='cancelamento'");
            psCancelCol.setInt(1, boardId);
            ResultSet rsCancelCol = psCancelCol.executeQuery();
            if (!rsCancelCol.next()) {
                System.out.println("Coluna de cancelamento não encontrada.");
                return;
            }
            int cancelColId = rsCancelCol.getInt(1);
            Timestamp now = new Timestamp(System.currentTimeMillis());
            PreparedStatement psUpdate = conn.prepareStatement("UPDATE cards SET column_id=? WHERE id=?");
            psUpdate.setInt(1, cancelColId);
            psUpdate.setInt(2, cardId);
            psUpdate.executeUpdate();
            PreparedStatement psMov = conn.prepareStatement(
                "INSERT INTO card_movements (card_id, from_column_id, to_column_id, moved_at) VALUES (?, ?, ?, ?)"
            );
            psMov.setInt(1, cardId);
            psMov.setInt(2, colId);
            psMov.setInt(3, cancelColId);
            psMov.setTimestamp(4, now);
            psMov.executeUpdate();
            System.out.println("Card cancelado.");
        } catch (SQLException e) {
            System.out.println("Erro ao cancelar card: " + e.getMessage());
        }
    }

    private void bloquearCard(int boardId) {
        try (Connection conn = connectDb()) {
            PreparedStatement ps = conn.prepareStatement(
                "SELECT id, title FROM cards WHERE board_id=? AND blocked=FALSE"
            );
            ps.setInt(1, boardId);
            ResultSet rs = ps.executeQuery();
            List<Integer> ids = new ArrayList<>();
            while (rs.next()) {
                System.out.println(rs.getInt(1) + " - " + rs.getString(2));
                ids.add(rs.getInt(1));
            }
            if (ids.isEmpty()) {
                System.out.println("Nenhum card disponível para bloqueio.");
                return;
            }
            System.out.print("ID do card para bloquear: ");
            int cardId = Integer.parseInt(sc.nextLine());
            if (!ids.contains(cardId)) {
                System.out.println("ID inválido.");
                return;
            }
            System.out.print("Motivo do bloqueio: ");
            String motivo = sc.nextLine();
            Timestamp now = new Timestamp(System.currentTimeMillis());
            PreparedStatement psUpdate = conn.prepareStatement("UPDATE cards SET blocked=TRUE WHERE id=?");
            psUpdate.setInt(1, cardId);
            psUpdate.executeUpdate();
            PreparedStatement psBlock = conn.prepareStatement(
                "INSERT INTO card_blocks (card_id, blocked_at, block_reason) VALUES (?, ?, ?)"
            );
            psBlock.setInt(1, cardId);
            psBlock.setTimestamp(2, now);
            psBlock.setString(3, motivo);
            psBlock.executeUpdate();
            System.out.println("Card bloqueado.");
        } catch (SQLException e) {
            System.out.println("Erro ao bloquear card: " + e.getMessage());
        }
    }

    private void desbloquearCard(int boardId) {
        try (Connection conn = connectDb()) {
            PreparedStatement ps = conn.prepareStatement(
                "SELECT id, title FROM cards WHERE board_id=? AND blocked=TRUE"
            );
            ps.setInt(1, boardId);
            ResultSet rs = ps.executeQuery();
            List<Integer> ids = new ArrayList<>();
            while (rs.next()) {
                System.out.println(rs.getInt(1) + " - " + rs.getString(2));
                ids.add(rs.getInt(1));
            }
            if (ids.isEmpty()) {
                System.out.println("Nenhum card bloqueado.");
                return;
            }
            System.out.print("ID do card para desbloquear: ");
            int cardId = Integer.parseInt(sc.nextLine());
            if (!ids.contains(cardId)) {
                System.out.println("ID inválido.");
                return;
            }
            System.out.print("Motivo do desbloqueio: ");
            String motivo = sc.nextLine();
            Timestamp now = new Timestamp(System.currentTimeMillis());
            PreparedStatement psUpdate = conn.prepareStatement("UPDATE cards SET blocked=FALSE WHERE id=?");
            psUpdate.setInt(1, cardId);
            psUpdate.executeUpdate();
            PreparedStatement psBlock = conn.prepareStatement(
                "UPDATE card_blocks SET unblocked_at=?, unblock_reason=? WHERE card_id=? AND unblocked_at IS NULL"
            );
            psBlock.setTimestamp(1, now);
            psBlock.setString(2, motivo);
            psBlock.setInt(3, cardId);
            psBlock.executeUpdate();
            System.out.println("Card desbloqueado.");
        } catch (SQLException e) {
            System.out.println("Erro ao desbloquear card: " + e.getMessage());
        }
    }

    private void relatorioTarefas(int boardId) {
        try (Connection conn = connectDb()) {
            PreparedStatement ps = conn.prepareStatement("SELECT id, title FROM cards WHERE board_id=?");
            ps.setInt(1, boardId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                int cardId = rs.getInt(1);
                System.out.println("\nCard: " + rs.getString(2));
                PreparedStatement psMov = conn.prepareStatement(
                    "SELECT col.name, m.moved_at FROM card_movements m JOIN columns col ON m.to_column_id=col.id WHERE m.card_id=? ORDER BY m.moved_at"
                );
                psMov.setInt(1, cardId);
                ResultSet rsMov = psMov.executeQuery();
                List<String> nomes = new ArrayList<>();
                List<Timestamp> datas = new ArrayList<>();
                while (rsMov.next()) {
                    nomes.add(rsMov.getString(1));
                    datas.add(rsMov.getTimestamp(2));
                }
                for (int i = 1; i < nomes.size(); i++) {
                    long tempo = datas.get(i).getTime() - datas.get(i-1).getTime();
                    long minutos = tempo / 60000;
                    System.out.println("  " + nomes.get(i-1) + " -> " + nomes.get(i) + ": " + minutos + " min");
                }
            }
        } catch (SQLException e) {
            System.out.println("Erro ao gerar relatório: " + e.getMessage());
        }
    }

    private void relatorioBloqueios(int boardId) {
        try (Connection conn = connectDb()) {
            PreparedStatement ps = conn.prepareStatement("SELECT id, title FROM cards WHERE board_id=?");
            ps.setInt(1, boardId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                int cardId = rs.getInt(1);
                System.out.println("\nCard: " + rs.getString(2));
                PreparedStatement psBlock = conn.prepareStatement(
                    "SELECT blocked_at, unblocked_at, block_reason, unblock_reason FROM card_blocks WHERE card_id=?"
                );
                psBlock.setInt(1, cardId);
                ResultSet rsBlock = psBlock.executeQuery();
                while (rsBlock.next()) {
                    Timestamp b = rsBlock.getTimestamp(1);
                    Timestamp u = rsBlock.getTimestamp(2);
                    String br = rsBlock.getString(3);
                    String ur = rsBlock.getString(4);
                    String tempo = (b != null && u != null) ? ((u.getTime()-b.getTime())/60000 + " min") : "Em bloqueio";
                    System.out.println("  Bloqueado em: " + b + ", Desbloqueado em: " + u + ", Tempo: " + tempo);
                    System.out.println("    Motivo bloqueio: " + br);
                    System.out.println("    Motivo desbloqueio: " + ur);
                }
            }
        } catch (SQLException e) {
            System.out.println("Erro ao gerar relatório: " + e.getMessage());
        }
    }
}
