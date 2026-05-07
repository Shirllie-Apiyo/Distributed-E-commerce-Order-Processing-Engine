using System.Globalization;
using System.Net;
using System.Net.Http.Json;
using System.Text.Json;

const string defaultBackendUrl = "http://localhost:8080";
string backendUrl = Environment.GetEnvironmentVariable("BACKEND_URL") ?? defaultBackendUrl;

var jsonOptions = new JsonSerializerOptions
{
    PropertyNameCaseInsensitive = true
};

using var httpClient = new HttpClient
{
    BaseAddress = new Uri(backendUrl.EndsWith("/") ? backendUrl : $"{backendUrl}/")
};

while (true)
{
    try
    {
        Console.Clear();
        Console.WriteLine("=== E-Commerce Sales Terminal ===");
        Console.WriteLine($"Backend: {httpClient.BaseAddress}");
        Console.WriteLine();

        List<Product>? products = await httpClient.GetFromJsonAsync<List<Product>>("api/products", jsonOptions);
        products ??= new List<Product>();

        PrintProductsTable(products);

        long productId = ReadLongInput("Enter Product ID to purchase: ");
        int quantity = ReadIntInput("Enter Quantity: ");

        var createOrderRequest = new CreateOrderRequest(productId, quantity);
        using HttpResponseMessage response = await httpClient.PostAsJsonAsync("api/orders", createOrderRequest);
        string payload = await response.Content.ReadAsStringAsync();

        if (response.IsSuccessStatusCode)
        {
            OrderReceipt? order = JsonSerializer.Deserialize<OrderReceipt>(payload, jsonOptions);
            if (order is not null)
            {
                PrintReceipt(order);
            }
            else
            {
                Console.WriteLine("Order placed, but no receipt payload was returned.");
            }
        }
        else if (response.StatusCode == HttpStatusCode.BadRequest)
        {
            ApiError? error = JsonSerializer.Deserialize<ApiError>(payload, jsonOptions);
            string message = error?.Message ?? "Insufficient stock available.";
            PrintError(message);
        }
        else
        {
            PrintError($"Unexpected error from backend: {(int)response.StatusCode} {response.ReasonPhrase}");
        }
    }
    catch (Exception exception)
    {
        PrintError($"Failed to process order: {exception.Message}");
    }

    Console.WriteLine();
    Console.Write("Place another order? (Y/N): ");
    string? answer = Console.ReadLine();
    if (!string.Equals(answer, "Y", StringComparison.OrdinalIgnoreCase))
    {
        break;
    }
}

static long ReadLongInput(string prompt)
{
    while (true)
    {
        Console.Write(prompt);
        string? input = Console.ReadLine();
        if (long.TryParse(input, out long value) && value > 0)
        {
            return value;
        }

        PrintError("Please enter a valid positive product ID.");
    }
}

static int ReadIntInput(string prompt)
{
    while (true)
    {
        Console.Write(prompt);
        string? input = Console.ReadLine();
        if (int.TryParse(input, out int value) && value > 0)
        {
            return value;
        }

        PrintError("Please enter a valid quantity greater than zero.");
    }
}

static void PrintProductsTable(IEnumerable<Product> products)
{
    Console.WriteLine("+----+----------------------+-----------+-------+");
    Console.WriteLine("| ID | Name                 | Price     | Stock |");
    Console.WriteLine("+----+----------------------+-----------+-------+");
    foreach (Product product in products)
    {
        string price = product.Price.ToString("F2", CultureInfo.InvariantCulture);
        Console.WriteLine($"| {product.Id,2} | {Trim(product.Name, 20),-20} | {price,9} | {product.StockQuantity,5} |");
    }

    Console.WriteLine("+----+----------------------+-----------+-------+");
}

static void PrintReceipt(OrderReceipt order)
{
    Console.ForegroundColor = ConsoleColor.Green;
    Console.WriteLine();
    Console.WriteLine("Order placed successfully.");
    Console.WriteLine($"Order ID: {order.Id}");
    Console.WriteLine($"Total Price: {order.TotalPrice.ToString("F2", CultureInfo.InvariantCulture)}");
    Console.ResetColor();
}

static void PrintError(string message)
{
    Console.ForegroundColor = ConsoleColor.Red;
    Console.WriteLine(message);
    Console.ResetColor();
}

static string Trim(string value, int maxLength)
{
    if (value.Length <= maxLength)
    {
        return value;
    }

    return value[..(maxLength - 3)] + "...";
}

public record Product(long Id, string Name, double Price, int StockQuantity);
public record CreateOrderRequest(long ProductId, int Quantity);
public record OrderReceipt(long Id, long ProductId, int Quantity, double TotalPrice, string Status);
public record ApiError(string Message);
